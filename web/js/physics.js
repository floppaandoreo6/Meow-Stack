// Deterministic 2D OBB Rigid-Body Physics Engine (Box2D-Lite style).
// Exact JavaScript port of PhysicsEngine.kt: SAT + Sutherland-Hodgman edge clipping,
// Circle-vs-OBB & Circle-vs-Circle, sequential impulse solver, Baumgarte correction,
// and sticky catnip weld joints.

import { EXPRESSION, PIECE_BY_ID } from './models.js';

export function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

export class Vec2 {
  constructor(x = 0, y = 0) {
    this.x = x;
    this.y = y;
  }
  add(o) { return new Vec2(this.x + o.x, this.y + o.y); }
  sub(o) { return new Vec2(this.x - o.x, this.y - o.y); }
  mul(s) { return new Vec2(this.x * s, this.y * s); }
  dot(o) { return this.x * o.x + this.y * o.y; }
  cross(o) { return this.x * o.y - this.y * o.x; }
  lenSq() { return this.x * this.x + this.y * this.y; }
  len() { return Math.sqrt(this.lenSq()); }
  normalized() {
    const l = this.len();
    return l > 1e-6 ? new Vec2(this.x / l, this.y / l) : new Vec2(0, 1);
  }
}

function rotateVec(v, angle) {
  const c = Math.cos(angle);
  const s = Math.sin(angle);
  return new Vec2(v.x * c - v.y * s, v.x * s + v.y * c);
}

function crossSV(s, v) {
  return new Vec2(-s * v.y, s * v.x);
}

export function normalizeAngle(a) {
  let r = a;
  const twoPi = Math.PI * 2;
  while (r > Math.PI) r -= twoPi;
  while (r < -Math.PI) r += twoPi;
  return r;
}

export class RigidBody {
  constructor({
    id,
    kind,
    x,
    y,
    angle = 0,
    isStatic = false,
    customW = kind.width,
    customH = kind.height,
    hasCatnipGlue = kind.stickyOnContact,
  }) {
    this.id = id;
    this.kind = kind;
    this.x = x;
    this.y = y;
    this.angle = angle;
    this.isStatic = isStatic;
    this.customW = customW;
    this.customH = customH;
    this.hasCatnipGlue = hasCatnipGlue;

    this.halfW = customW * 0.5;
    this.halfH = customH * 0.5;
    this.isRound = !isStatic && kind.isRound;
    this.radius = Math.min(this.halfW, this.halfH) * 0.98;

    this.vx = 0;
    this.vy = 0;
    this.omega = 0;

    if (isStatic) {
      this.mass = 0;
      this.invMass = 0;
      this.inertia = 0;
      this.invInertia = 0;
    } else if (this.isRound) {
      this.mass = Math.PI * this.radius * this.radius * kind.density;
      this.invMass = 1 / this.mass;
      this.inertia = 0.5 * this.mass * this.radius * this.radius;
      this.invInertia = 1 / this.inertia;
    } else {
      this.mass = customW * customH * kind.density;
      this.invMass = 1 / this.mass;
      this.inertia = (this.mass * (customW * customW + customH * customH)) / 12;
      this.invInertia = 1 / this.inertia;
    }

    this.restitution = isStatic ? 0.05 : kind.restitution;
    this.friction = isStatic ? 0.88 : kind.friction;

    this.hasLanded = isStatic;
    this.landedTimer = 0;
    this.happyTimer = 0;
    this.panicTimer = 0;
    this.squash = 0;
    this.squashVel = 0;
    this.expression = EXPRESSION.NORMAL;
    this.fellOut = false;
    this.age = 0;
    this.glued = false;
    this.settled = isStatic;
    this.settleCounter = 0;
  }

  getCorners() {
    const c = Math.cos(this.angle);
    const s = Math.sin(this.angle);
    const axX = c * this.halfW;
    const axY = s * this.halfW;
    const ayX = -s * this.halfH;
    const ayY = c * this.halfH;
    return [
      new Vec2(this.x - axX - ayX, this.y - axY - ayY),
      new Vec2(this.x + axX - ayX, this.y + axY - ayY),
      new Vec2(this.x + axX + ayX, this.y + axY + ayY),
      new Vec2(this.x - axX + ayX, this.y - axY + ayY),
    ];
  }

  getAxisX() { return new Vec2(Math.cos(this.angle), Math.sin(this.angle)); }
  getAxisY() { return new Vec2(-Math.sin(this.angle), Math.cos(this.angle)); }

  localToWorld(local) {
    const r = rotateVec(local, this.angle);
    return new Vec2(this.x + r.x, this.y + r.y);
  }

  worldToLocal(world) {
    return rotateVec(new Vec2(world.x - this.x, world.y - this.y), -this.angle);
  }

  topY() {
    if (this.isRound) return this.y + this.radius;
    const c = Math.abs(Math.cos(this.angle));
    const s = Math.abs(Math.sin(this.angle));
    return this.y + this.halfW * s + this.halfH * c;
  }

  bottomY() {
    if (this.isRound) return this.y - this.radius;
    const c = Math.abs(Math.cos(this.angle));
    const s = Math.abs(Math.sin(this.angle));
    return this.y - (this.halfW * s + this.halfH * c);
  }
}

export class PhysicsWorld {
  constructor() {
    this.tableWidth = 8.2;
    this.tableHeight = 1.4;
    this.gravity = -13.8;
    this.fallKillY = -5.5;

    this.tableBody = new RigidBody({
      id: 0,
      kind: PIECE_BY_ID.mochi_tabby,
      x: 0,
      y: -this.tableHeight * 0.5,
      angle: 0,
      isStatic: true,
      customW: this.tableWidth,
      customH: this.tableHeight,
      hasCatnipGlue: false,
    });

    this.bodies = [];
    this.weldJoints = [];
    this.nextId = 1;
  }

  reset() {
    this.bodies = [];
    this.weldJoints = [];
    this.nextId = 1;
  }

  spawnBody(kind, x, y, angle = 0, vx = 0, vy = 0, omega = 0, hasCatnipGlue = kind.stickyOnContact) {
    const b = new RigidBody({
      id: this.nextId++,
      kind,
      x,
      y,
      angle,
      isStatic: false,
      hasCatnipGlue,
    });
    b.vx = vx;
    b.vy = vy;
    b.omega = omega;
    this.bodies.push(b);
    return b;
  }

  step(dt, windForce, laserTarget, onCollision) {
    const clampedDt = clamp(dt, 0, 0.04);
    if (clampedDt <= 0) return [];

    const subSteps = 4;
    const subDt = clampedDt / subSteps;
    const fellOutList = [];
    const eventMap = new Map();

    for (let step = 0; step < subSteps; step++) {
      // 1. Forces & velocity integration
      for (const b of this.bodies) {
        if (b.isStatic || b.fellOut) continue;
        b.age += subDt;
        const gScale = !b.hasLanded && b.kind.isSpecialNyan ? 0.68 : 1.0;
        b.vy += this.gravity * gScale * subDt;

        if (Math.abs(windForce) > 0.02) {
          const altFactor = !b.hasLanded ? 1.0 : clamp(b.y / 14, 0, 0.85);
          const massScale = clamp(1.1 / (b.mass + 0.5), 0.35, 1.3);
          const rollWindBoost = b.isRound ? 1.55 : 1.0;
          b.vx += windForce * altFactor * massScale * rollWindBoost * 1.45 * subDt;
        }

        if (
          laserTarget &&
          b.hasLanded &&
          (b.kind.category === 'CAT' || b.kind.isSpecialNyan) &&
          b.y > -0.5
        ) {
          const dx = laserTarget.x - b.x;
          const dy = laserTarget.y - b.y;
          const distSq = dx * dx + dy * dy;
          if (distSq < 36 && distSq > 0.25) {
            const wiggle = Math.sin(b.age * 16 + b.id) * 0.65;
            b.omega += (clamp(dx, -1, 1) * 0.55 + wiggle) * subDt;
          }
        }

        const linDamp = b.isRound ? 0.999 : b.settled ? 0.9 : 0.996;
        const angDamp = b.isRound ? 0.9985 : b.settled ? 0.85 : 0.992;
        b.vx = clamp(b.vx * linDamp, -18, 18);
        b.vy = clamp(b.vy * linDamp, -22, 14);
        b.omega = clamp(b.omega * angDamp, b.isRound ? -16 : -9, b.isRound ? 16 : 9);
      }

      // 2. Collision detection
      const manifolds = [];
      for (let i = 0; i < this.bodies.length; i++) {
        const b = this.bodies[i];
        if (b.fellOut) continue;
        const tm = this._detectCollision(this.tableBody, b);
        if (tm) manifolds.push(tm);
        for (let j = i + 1; j < this.bodies.length; j++) {
          const b2 = this.bodies[j];
          if (b2.fellOut) continue;
          const maxR = Math.max(b.halfW, b.halfH) + Math.max(b2.halfW, b2.halfH) + 0.8;
          if (Math.abs(b.x - b2.x) > maxR || Math.abs(b.y - b2.y) > maxR) continue;
          const m = this._detectCollision(b, b2);
          if (m) manifolds.push(m);
        }
      }

      // 3. Sequential impulse solver (10 iterations)
      for (let iter = 0; iter < 10; iter++) {
        for (const m of manifolds) {
          this._solveManifold(m, iter === 0, eventMap);
        }
        for (const j of this.weldJoints) {
          this._solveWeldJoint(j, subDt);
        }
      }

      // 4. Position integration
      for (const b of this.bodies) {
        if (b.isStatic || b.fellOut) continue;
        b.x += b.vx * subDt;
        b.y += b.vy * subDt;
        b.angle += b.omega * subDt;
      }

      // 5. Baumgarte position correction
      for (const m of manifolds) {
        this._correctPositions(m);
      }
    }

    // 6. Emit collision events & form sticky weld joints
    for (const ev of eventMap.values()) {
      if (ev.firstLandingBody) {
        const landed = ev.firstLandingBody;
        const other = landed === ev.bodyA ? ev.bodyB : ev.bodyA;
        if (landed.hasCatnipGlue && !landed.glued && !other.fellOut) {
          this._attachGlue(other, landed);
        }
      }
      if (onCollision) onCollision(ev);
    }

    // 7. Squash/stretch, expressions, settle timers, fall-out check
    const survivors = [];
    for (const b of this.bodies) {
      const k = 190;
      const damp = 14;
      const acc = -k * b.squash - damp * b.squashVel;
      b.squashVel += acc * clampedDt;
      b.squash = clamp(b.squash + b.squashVel * clampedDt, -0.18, 0.34);

      if (b.hasLanded) b.landedTimer += clampedDt;
      if (b.happyTimer > 0) b.happyTimer -= clampedDt;
      if (b.panicTimer > 0) b.panicTimer -= clampedDt;

      const speed = Math.sqrt(b.vx * b.vx + b.vy * b.vy);
      const canSleep = !b.isRound || (speed < 0.04 && Math.abs(b.omega) < 0.08);
      if (b.hasLanded && canSleep && speed < 0.22 && Math.abs(b.omega) < 0.25) {
        b.settleCounter += clampedDt;
        if (b.settleCounter > 0.35) b.settled = true;
      } else if (!canSleep || speed > 0.48 || Math.abs(b.omega) > 0.5) {
        b.settled = false;
        b.settleCounter = 0;
      }

      const tilted = Math.abs(normalizeAngle(b.angle));
      if (b.y < -0.25 || b.vy < -5.2 || b.panicTimer > 0 || (tilted > 0.65 && Math.abs(b.omega) > 1.2)) {
        b.expression = EXPRESSION.PANIC;
      } else if (b.happyTimer > 0 || (b.settled && b.hasLanded)) {
        b.expression = EXPRESSION.HAPPY;
      } else {
        b.expression = EXPRESSION.NORMAL;
      }

      if (b.y < this.fallKillY) {
        b.fellOut = true;
        fellOutList.push(b);
        this.weldJoints = this.weldJoints.filter((j) => j.bodyA !== b && j.bodyB !== b);
      } else {
        survivors.push(b);
      }
    }
    this.bodies = survivors;

    return fellOutList;
  }

  _attachGlue(anchor, sticker) {
    sticker.glued = true;
    const localOffsetB = anchor.worldToLocal(new Vec2(sticker.x, sticker.y));
    this.weldJoints.push({
      bodyA: anchor,
      bodyB: sticker,
      localOffsetB,
      relativeAngle: sticker.angle - anchor.angle,
    });
  }

  _solveWeldJoint(j, dt) {
    const a = j.bodyA;
    const b = j.bodyB;
    if (b.fellOut || a.fellOut) return;

    const desiredPos = a.localToWorld(j.localOffsetB);
    const errX = desiredPos.x - b.x;
    const errY = desiredPos.y - b.y;
    const errAngle = normalizeAngle(a.angle + j.relativeAngle - b.angle);

    const totalInvMass = a.invMass + b.invMass;
    if (totalInvMass > 0) {
      const kPos = 0.52;
      const ix = (errX * kPos) / totalInvMass;
      const iy = (errY * kPos) / totalInvMass;
      if (!a.isStatic) {
        a.x -= ix * a.invMass * 0.45;
        a.y -= iy * a.invMass * 0.45;
        a.vx += ((b.vx - a.vx) * 0.25 * a.invMass) / totalInvMass;
        a.vy += ((b.vy - a.vy) * 0.25 * a.invMass) / totalInvMass;
      }
      if (!b.isStatic) {
        b.x += ix * b.invMass * 0.9;
        b.y += iy * b.invMass * 0.9;
        b.vx += (a.vx - b.vx) * 0.55;
        b.vy += (a.vy - b.vy) * 0.55;
      }
    }

    const totalInvI = a.invInertia + b.invInertia;
    if (totalInvI > 0) {
      const angPull = errAngle * 0.48;
      if (!a.isStatic) {
        a.angle -= angPull * (a.invInertia / totalInvI) * 0.35;
        a.omega += (b.omega - a.omega) * 0.15;
      }
      if (!b.isStatic) {
        b.angle += angPull * (b.invInertia / totalInvI) * 0.85;
        b.omega += (a.omega - b.omega) * 0.5;
      }
    }

    if (dt > 0 && errX * errX + errY * errY > 6) {
      b.glued = false;
    }
  }

  _solveManifold(m, recordEvents, eventMap) {
    const a = m.a;
    const b = m.b;
    const n = m.normal;
    const contactCount = m.contacts.length;
    if (contactCount <= 0) return;

    const mu = Math.sqrt(a.friction * b.friction);
    const rest = Math.max(a.restitution, b.restitution);

    for (const c of m.contacts) {
      const ra = new Vec2(c.point.x - a.x, c.point.y - a.y);
      const rb = new Vec2(c.point.x - b.x, c.point.y - b.y);

      const va = new Vec2(a.vx, a.vy).add(crossSV(a.omega, ra));
      const vb = new Vec2(b.vx, b.vy).add(crossSV(b.omega, rb));
      const rv = vb.sub(va);

      const velAlongNormal = rv.dot(n);
      if (velAlongNormal > 0) continue;

      if (recordEvents) {
        const impact = -velAlongNormal;
        const lo = Math.min(a.id, b.id);
        const hi = Math.max(a.id, b.id);
        const key = `${lo}:${hi}`;

        if (!b.hasLanded && a.hasLanded && impact >= 0) {
          b.hasLanded = true;
          b.happyTimer = 1.0;
          eventMap.set(key, { bodyA: a, bodyB: b, point: c.point, impactSpeed: impact, firstLandingBody: b });
        } else if (!a.hasLanded && b.hasLanded && impact >= 0) {
          a.hasLanded = true;
          a.happyTimer = 1.0;
          eventMap.set(key, { bodyA: a, bodyB: b, point: c.point, impactSpeed: impact, firstLandingBody: a });
        }
        if (impact > 0.7) {
          const prev = eventMap.get(key);
          if (!prev || impact > prev.impactSpeed) {
            if (impact > 1.2) {
              const sq = Math.min(impact * 0.042, 0.3);
              if (!a.isStatic) a.squash = Math.max(a.squash, sq * 0.5);
              if (!b.isStatic) b.squash = Math.max(b.squash, sq);
              if (impact > 4.2) {
                if (!a.isStatic) a.settled = false;
                if (!b.isStatic) b.settled = false;
              }
            }
            eventMap.set(key, {
              bodyA: a,
              bodyB: b,
              point: c.point,
              impactSpeed: impact,
              firstLandingBody: prev ? prev.firstLandingBody : null,
            });
          }
        }
      }

      const e = -velAlongNormal < 1.35 ? 0 : rest;
      const raCrossN = ra.cross(n);
      const rbCrossN = rb.cross(n);
      const invMassSum =
        a.invMass +
        b.invMass +
        raCrossN * raCrossN * a.invInertia +
        rbCrossN * rbCrossN * b.invInertia;
      if (invMassSum <= 1e-6) continue;

      const j = (-(1 + e) * velAlongNormal) / (invMassSum * contactCount);
      const impX = n.x * j;
      const impY = n.y * j;

      if (!a.isStatic) {
        a.vx -= impX * a.invMass;
        a.vy -= impY * a.invMass;
        a.omega -= (ra.x * impY - ra.y * impX) * a.invInertia;
      }
      if (!b.isStatic) {
        b.vx += impX * b.invMass;
        b.vy += impY * b.invMass;
        b.omega += (rb.x * impY - rb.y * impX) * b.invInertia;
      }

      // Coulomb tangent friction
      const va2 = new Vec2(a.vx, a.vy).add(crossSV(a.omega, ra));
      const vb2 = new Vec2(b.vx, b.vy).add(crossSV(b.omega, rb));
      const rv2 = vb2.sub(va2);
      const vn2 = rv2.dot(n);
      const tRaw = new Vec2(rv2.x - n.x * vn2, rv2.y - n.y * vn2);
      if (tRaw.lenSq() > 1e-8) {
        const t = tRaw.normalized();
        const raCrossT = ra.cross(t);
        const rbCrossT = rb.cross(t);
        const invMassT =
          a.invMass +
          b.invMass +
          raCrossT * raCrossT * a.invInertia +
          rbCrossT * rbCrossT * b.invInertia;
        const jtRaw = -rv2.dot(t) / (invMassT * contactCount);
        const maxFriction = j * mu;
        const jt = clamp(jtRaw, -maxFriction, maxFriction);
        const fx = t.x * jt;
        const fy = t.y * jt;
        if (!a.isStatic) {
          a.vx -= fx * a.invMass;
          a.vy -= fy * a.invMass;
          a.omega -= (ra.x * fy - ra.y * fx) * a.invInertia;
        }
        if (!b.isStatic) {
          b.vx += fx * b.invMass;
          b.vy += fy * b.invMass;
          b.omega += (rb.x * fy - rb.y * fx) * b.invInertia;
        }
      }
    }
  }

  _correctPositions(m) {
    let maxPen = 0;
    for (const c of m.contacts) {
      if (c.penetration > maxPen) maxPen = c.penetration;
    }
    const slop = 0.014;
    const percent = 0.44;
    const invMassSum = m.a.invMass + m.b.invMass;
    if (invMassSum <= 0 || maxPen <= slop) return;
    const corrMag = ((maxPen - slop) / invMassSum) * percent;
    const cx = m.normal.x * corrMag;
    const cy = m.normal.y * corrMag;
    if (!m.a.isStatic) {
      m.a.x -= cx * m.a.invMass;
      m.a.y -= cy * m.a.invMass;
    }
    if (!m.b.isStatic) {
      m.b.x += cx * m.b.invMass;
      m.b.y += cy * m.b.invMass;
    }
  }

  _detectCollision(a, b) {
    if (a.isRound && b.isRound) return this._detectCircleCircle(a, b);
    if (a.isRound && !b.isRound) return this._detectCircleOBB(a, b, true);
    if (!a.isRound && b.isRound) return this._detectCircleOBB(b, a, false);
    return this._detectOBB(a, b);
  }

  _detectCircleCircle(a, b) {
    const diff = new Vec2(b.x - a.x, b.y - a.y);
    const rSum = a.radius + b.radius;
    const distSq = diff.lenSq();
    if (distSq >= rSum * rSum) return null;
    const dist = Math.sqrt(distSq);
    const normal = dist > 1e-5 ? diff.mul(1 / dist) : new Vec2(0, 1);
    const point = new Vec2(a.x + normal.x * a.radius, a.y + normal.y * a.radius);
    return { a, b, normal, contacts: [{ point, penetration: rSum - dist }] };
  }

  _detectCircleOBB(circle, box, flipNormal) {
    const local = box.worldToLocal(new Vec2(circle.x, circle.y));
    const clampedX = clamp(local.x, -box.halfW, box.halfW);
    const clampedY = clamp(local.y, -box.halfH, box.halfH);
    let closest = new Vec2(clampedX, clampedY);
    let localNormal;
    let penetration;

    const dx = local.x - clampedX;
    const dy = local.y - clampedY;
    const distSq = dx * dx + dy * dy;
    if (distSq > 1e-8) {
      if (distSq >= circle.radius * circle.radius) return null;
      const dist = Math.sqrt(distSq);
      localNormal = new Vec2(dx / dist, dy / dist);
      penetration = circle.radius - dist;
    } else {
      const distRight = box.halfW - local.x;
      const distLeft = box.halfW + local.x;
      const distTop = box.halfH - local.y;
      const distBot = box.halfH + local.y;
      const minDist = Math.min(distRight, distLeft, distTop, distBot);
      if (minDist === distTop) {
        closest = new Vec2(local.x, box.halfH);
        localNormal = new Vec2(0, 1);
      } else if (minDist === distBot) {
        closest = new Vec2(local.x, -box.halfH);
        localNormal = new Vec2(0, -1);
      } else if (minDist === distRight) {
        closest = new Vec2(box.halfW, local.y);
        localNormal = new Vec2(1, 0);
      } else {
        closest = new Vec2(-box.halfW, local.y);
        localNormal = new Vec2(-1, 0);
      }
      penetration = circle.radius + minDist;
    }

    const worldPoint = box.localToWorld(closest);
    const normalBoxToCircle = rotateVec(localNormal, box.angle);
    if (flipNormal) {
      return {
        a: circle,
        b: box,
        normal: normalBoxToCircle.mul(-1),
        contacts: [{ point: worldPoint, penetration }],
      };
    }
    return {
      a: box,
      b: circle,
      normal: normalBoxToCircle,
      contacts: [{ point: worldPoint, penetration }],
    };
  }

  _detectOBB(a, b) {
    const cornersA = a.getCorners();
    const cornersB = b.getCorners();
    const axes = [a.getAxisX(), a.getAxisY(), b.getAxisX(), b.getAxisY()];

    let minOverlap = Infinity;
    let bestAxis = axes[0];
    let bestAxisIdx = 0;

    for (let i = 0; i < axes.length; i++) {
      const axis = axes[i];
      const [minA, maxA] = project(cornersA, axis);
      const [minB, maxB] = project(cornersB, axis);
      const overlap = Math.min(maxA, maxB) - Math.max(minA, minB);
      if (overlap <= 0) return null;
      const adjusted = i < 2 ? overlap * 0.995 : overlap;
      if (adjusted < minOverlap) {
        minOverlap = overlap;
        bestAxis = axis;
        bestAxisIdx = i;
      }
    }

    const d = new Vec2(b.x - a.x, b.y - a.y);
    let normal = bestAxis;
    if (d.dot(normal) < 0) normal = normal.mul(-1);

    const refIsA = bestAxisIdx < 2;
    const refCorners = refIsA ? cornersA : cornersB;
    const incCorners = refIsA ? cornersB : cornersA;
    const refNormal = refIsA ? normal : normal.mul(-1);

    const [refV1, refV2] = findBestEdge(refCorners, refNormal);
    const [incV1, incV2] = findBestEdge(incCorners, refNormal.mul(-1));

    const refDir = refV2.sub(refV1).normalized();
    const sideOffset1 = refDir.dot(refV1);
    const clipped1 = clipSegment([incV1, incV2], refDir, sideOffset1);
    if (clipped1.length < 2) {
      return { a, b, normal, contacts: [{ point: incV1.add(incV2).mul(0.5), penetration: minOverlap }] };
    }

    const sideOffset2 = refDir.mul(-1).dot(refV2);
    const clipped2 = clipSegment(clipped1, refDir.mul(-1), sideOffset2);
    const refPlaneOffset = refNormal.dot(refV1);

    const contacts = [];
    for (const p of clipped2) {
      const pen = refPlaneOffset - refNormal.dot(p);
      if (pen >= -0.01) {
        contacts.push({ point: p, penetration: Math.max(pen, 0) });
      }
    }
    if (contacts.length === 0) {
      return { a, b, normal, contacts: [{ point: incV1.add(incV2).mul(0.5), penetration: minOverlap }] };
    }
    return { a, b, normal, contacts };
  }

  getMaxTowerHeight() {
    let maxY = 0;
    for (const b of this.bodies) {
      if (!b.fellOut && b.hasLanded && b.y > -0.2) {
        maxY = Math.max(maxY, b.topY());
      }
    }
    return maxY;
  }

  getTopSupportBodyAtX(worldX) {
    let best = this.tableBody;
    let bestY = 0;
    for (const b of this.bodies) {
      if (b.fellOut || !b.hasLanded) continue;
      const reach = Math.max(b.halfW, b.halfH) + 0.5;
      if (Math.abs(b.x - worldX) <= reach) {
        const top = b.topY();
        if (top > bestY) {
          bestY = top;
          best = b;
        }
      }
    }
    return best;
  }

  getStackedCount() {
    let n = 0;
    for (const b of this.bodies) {
      if (!b.fellOut && b.hasLanded) n++;
    }
    return n;
  }
}

function project(corners, axis) {
  let mn = Infinity;
  let mx = -Infinity;
  for (const c of corners) {
    const p = c.dot(axis);
    if (p < mn) mn = p;
    if (p > mx) mx = p;
  }
  return [mn, mx];
}

function findBestEdge(corners, normal) {
  let bestDot = -Infinity;
  let bestIdx = 0;
  for (let i = 0; i < 4; i++) {
    const v1 = corners[i];
    const v2 = corners[(i + 1) % 4];
    const edge = v2.sub(v1);
    const edgeNormal = new Vec2(edge.y, -edge.x).normalized();
    const d = edgeNormal.dot(normal);
    if (d > bestDot) {
      bestDot = d;
      bestIdx = i;
    }
  }
  return [corners[bestIdx], corners[(bestIdx + 1) % 4]];
}

function clipSegment(pts, normal, offset) {
  const out = [];
  if (pts.length < 2) return out;
  const p1 = pts[0];
  const p2 = pts[1];
  const d1 = normal.dot(p1) - offset;
  const d2 = normal.dot(p2) - offset;
  if (d1 >= 0) out.push(p1);
  if (d2 >= 0) out.push(p2);
  if (d1 * d2 < 0) {
    const t = d1 / (d1 - d2);
    out.push(new Vec2(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t));
  }
  return out;
}
