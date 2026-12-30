// Exact web port of Meow Stack data models, 17 meme cats/goofs, biomes, palette, and localStorage stats.

export const COLORS = {
  plumOutline: '#221A2C',
  plumDeep: '#2D1B4E',
  plumPanel: '#3A2857',
  plumSurface: '#473368',
  plumSoft: '#624A87',

  creamMilk: '#FFF6E5',
  creamWarm: '#FFE8C8',
  paperTan: '#F3D5A5',

  tabbyOrange: '#FF9F43',
  tabbyOrangeDark: '#E1702A',
  bubblegumPink: '#FF6B9D',
  bubblegumPinkDark: '#D63B70',
  butterGold: '#FFD93D',
  butterGoldDark: '#D9A414',
  mintLeaf: '#2ED573',
  mintLeafDark: '#1A9E52',
  skyCyan: '#48DBFB',
  skyCyanDark: '#1E9BB8',
  berryPurple: '#9B5DE5',
  berryPurpleDark: '#6E35B3',
  tomatoRed: '#FF5252',
  tomatoRedDark: '#C62828',

  roofSky: ['#46C2FF', '#8BE9FD', '#FFE2B3'],
  sunsetSky: ['#5D4696', '#FF7A8A', '#FFD166'],
  cloudSky: ['#56CCF2', '#B5E8FF', '#FFD8EC'],
  spaceSky: ['#0E0B24', '#23194E', '#512D6D'],

  woodTop: '#C98A4B',
  woodMid: '#9E6230',
  woodDark: '#6E3F1E',
  grassTop: '#54E37E',
  grassDark: '#26A65B',
};

export const RAINBOW_COLORS = [
  '#FF5252',
  '#FF9F43',
  '#FFD93D',
  '#2ED573',
  '#48DBFB',
  '#9B5DE5',
];

export const GAME_MODES = {
  STACK: {
    id: 'STACK',
    label: 'STACK',
    desc: '3 lives · Classic tower',
  },
  GOOF: {
    id: 'GOOF',
    label: 'GOOF',
    desc: '60s frenzy · Extra goofs',
  },
  ZEN: {
    id: 'ZEN',
    label: 'ZEN',
    desc: 'No limits · Pure purrs',
  },
  BENGAL: {
    id: 'BENGAL',
    label: 'Hamilton n Sylvie',
    desc: '3 lives · Hamilton & Sylvie duo!',
  },
};

export const SCREEN_STATE = {
  TITLE: 'TITLE',
  PLAYING: 'PLAYING',
  PAUSED: 'PAUSED',
  GAME_OVER: 'GAME_OVER',
};

export const CATEGORY = {
  CAT: 'CAT',
  GOOF: 'GOOF',
  RARE: 'RARE',
  SPECIAL: 'SPECIAL',
};

export const EXPRESSION = {
  NORMAL: 'NORMAL',
  PANIC: 'PANIC',
  HAPPY: 'HAPPY',
};

export function getBiomeFromMeters(meters) {
  if (meters < 25) return 'ROOFTOP';
  if (meters < 55) return 'SUNSET';
  if (meters < 90) return 'CLOUDS';
  return 'COSMOS';
}

export const PIECE_KINDS = [
  {
    id: 'mochi_tabby',
    displayName: 'CHONK TABBY',
    bio: 'Plump smiling ginger loaf. Purrs at 120 decibels.',
    category: CATEGORY.CAT,
    width: 1.68,
    height: 1.79,
    density: 1.1,
    restitution: 0.08,
    friction: 0.76,
    points: 100,
    massRating: 3,
    bounceRating: 1,
    gripRating: 4,
    spawnWeight: 1.4,
    accentColor: '#FF9F43',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'noodle_tux',
    displayName: 'LONG BOI TUX',
    bio: 'Longcat is loooong. Iconic bridge or chaotic seesaw!',
    category: CATEGORY.CAT,
    width: 3.12,
    height: 1.09,
    density: 0.95,
    restitution: 0.08,
    friction: 0.7,
    points: 130,
    massRating: 3,
    bounceRating: 1,
    gripRating: 3,
    spawnWeight: 1.08,
    accentColor: '#625A78',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'chonk_loaf',
    displayName: 'OH LAWD LOAF',
    bio: 'Absolute unit. Heavy chonk anchors towers (or crushes them).',
    category: CATEGORY.CAT,
    width: 2.02,
    height: 2.04,
    density: 1.85,
    restitution: 0.04,
    friction: 0.88,
    points: 150,
    massRating: 5,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 0.88,
    accentColor: '#C47A53',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'tiny_bean',
    displayName: 'POLITE KITTEN',
    bio: 'No thoughts, just polite smile. Cute little wildcard!',
    category: CATEGORY.CAT,
    width: 1.06,
    height: 1.58,
    density: 0.78,
    restitution: 0.14,
    friction: 0.68,
    points: 120,
    massRating: 1,
    bounceRating: 2,
    gripRating: 3,
    spawnWeight: 1.15,
    accentColor: '#FFD8A8',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'box_cat',
    displayName: 'FITS & SITS',
    bio: 'Cardboard box king. High-friction stacking champion!',
    category: CATEGORY.CAT,
    width: 2.08,
    height: 1.46,
    density: 1.0,
    restitution: 0.05,
    friction: 0.92,
    points: 110,
    massRating: 2,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 1.2,
    accentColor: '#D99E66',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'butter_toast',
    displayName: 'INBREAD CAT',
    bio: 'Buttered toast meme! Slides like an ice skate unless wedged.',
    category: CATEGORY.GOOF,
    width: 1.56,
    height: 1.55,
    density: 0.88,
    restitution: 0.12,
    friction: 0.18,
    points: 200,
    massRating: 2,
    bounceRating: 2,
    gripRating: 1,
    spawnWeight: 0.88,
    accentColor: '#FFD93D',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'rubber_duck',
    displayName: 'DRIP DUCK',
    bio: 'Cool sunglasses, zero traction, maximum squeaky boing!',
    category: CATEGORY.GOOF,
    width: 1.4,
    height: 1.66,
    density: 0.72,
    restitution: 0.56,
    friction: 0.52,
    points: 220,
    massRating: 1,
    bounceRating: 5,
    gripRating: 2,
    spawnWeight: 0.76,
    accentColor: '#FFEA52',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'tuna_can',
    displayName: 'SMUDGE TUNA',
    bio: 'Unimpressed dinner-table meme cat guarding the heavy tin.',
    category: CATEGORY.GOOF,
    width: 1.32,
    height: 1.92,
    density: 1.9,
    restitution: 0.06,
    friction: 0.62,
    points: 170,
    massRating: 5,
    bounceRating: 1,
    gripRating: 3,
    spawnWeight: 0.86,
    accentColor: '#48DBFB',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'yarn_ball',
    displayName: 'YARN CHAOS',
    bio: 'True rolling ball! Rolls off slopes unless you cradle it!',
    category: CATEGORY.GOOF,
    width: 1.6,
    height: 1.38,
    density: 0.88,
    restitution: 0.56,
    friction: 0.44,
    points: 280,
    massRating: 2,
    bounceRating: 5,
    gripRating: 1,
    spawnWeight: 1.05,
    accentColor: '#FF6B9D',
    stickyOnContact: false,
    isRound: true,
    isSpecialNyan: false,
  },
  {
    id: 'cosmic_cat',
    displayName: 'SLAY QUEEN',
    bio: 'Crowned fluffy meme royalty! Sticky golden paws grip tight!',
    category: CATEGORY.RARE,
    width: 1.84,
    height: 1.89,
    density: 1.25,
    restitution: 0.02,
    friction: 0.98,
    points: 350,
    massRating: 4,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 0.34,
    accentColor: '#B388FF',
    stickyOnContact: true,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'grumpy_cat',
    displayName: 'GRUMPUS',
    bio: 'Hates gravity. Hates stacking. Refuses to bounce.',
    category: CATEGORY.CAT,
    width: 1.48,
    height: 1.93,
    density: 1.45,
    restitution: 0.03,
    friction: 0.86,
    points: 160,
    massRating: 4,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 0.95,
    accentColor: '#A58D78',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'bongo_cat',
    displayName: 'BONGO BOI',
    bio: 'Paws up, ready to drum on whoever lands below!',
    category: CATEGORY.CAT,
    width: 1.44,
    height: 1.81,
    density: 0.85,
    restitution: 0.24,
    friction: 0.62,
    points: 150,
    massRating: 2,
    bounceRating: 3,
    gripRating: 3,
    spawnWeight: 0.98,
    accentColor: '#FFD8A8',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'keyboard_cat',
    displayName: 'MAESTRO CAT',
    bio: 'Plays you off the tower with smooth synth chords.',
    category: CATEGORY.CAT,
    width: 1.96,
    height: 1.95,
    density: 1.25,
    restitution: 0.06,
    friction: 0.8,
    points: 210,
    massRating: 3,
    bounceRating: 1,
    gripRating: 4,
    spawnWeight: 0.86,
    accentColor: '#48DBFB',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'maxwell_cat',
    displayName: 'MAXWELL',
    bio: 'Suspiciously round tuxedo loaf that loves to spin!',
    category: CATEGORY.CAT,
    width: 1.62,
    height: 1.76,
    density: 0.95,
    restitution: 0.14,
    friction: 0.36,
    points: 180,
    massRating: 2,
    bounceRating: 2,
    gripRating: 2,
    spawnWeight: 0.92,
    accentColor: '#7B6D8D',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'nyan_cat',
    displayName: 'NYAN CAT',
    bio: 'SPECIAL! Rainbow frosting floats gently, sticks tight & gives +500!',
    category: CATEGORY.SPECIAL,
    width: 1.56,
    height: 1.88,
    density: 1.15,
    restitution: 0.02,
    friction: 0.98,
    points: 500,
    massRating: 3,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 0.42,
    accentColor: '#FF6B9D',
    stickyOnContact: true,
    isRound: false,
    isSpecialNyan: true,
  },
  {
    id: 'silver_bengal',
    displayName: 'Sylvie',
    bio: 'Sylvie the sleek spotted silver Bengal! Cozy, poised, and super grippy.',
    category: CATEGORY.RARE,
    width: 1.98,
    height: 1.61,
    density: 1.25,
    restitution: 0.05,
    friction: 0.84,
    points: 220,
    massRating: 3,
    bounceRating: 1,
    gripRating: 5,
    spawnWeight: 0.52,
    accentColor: '#B8C2CC',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
  {
    id: 'brown_bengal',
    displayName: 'Hamilton',
    bio: 'Hamilton the golden-brown Bengal lounge champ with ringed tail balance!',
    category: CATEGORY.RARE,
    width: 2.38,
    height: 1.6,
    density: 1.35,
    restitution: 0.07,
    friction: 0.82,
    points: 240,
    massRating: 4,
    bounceRating: 1,
    gripRating: 4,
    spawnWeight: 0.52,
    accentColor: '#C4864D',
    stickyOnContact: false,
    isRound: false,
    isSpecialNyan: false,
  },
];

export const PIECE_BY_ID = Object.fromEntries(PIECE_KINDS.map((k) => [k.id, k]));

export function spriteUrlFor(kind) {
  return `assets/cats/cat_${kind.id}.png`;
}

const STORAGE_KEY = 'meow_stack_stats_v1';

export class StatsStore {
  constructor() {
    this.stats = this._load();
  }

  _default() {
    return {
      bestStack: 0,
      bestGoof: 0,
      bestZen: 0,
      bestBengal: 0,
      maxHeightMeters: 0,
      totalStacked: 0,
      discoveredIds: [],
      soundEnabled: true,
    };
  }

  _load() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return this._default();
      const parsed = JSON.parse(raw);
      return {
        ...this._default(),
        ...parsed,
        discoveredIds: Array.isArray(parsed.discoveredIds) ? parsed.discoveredIds : [],
      };
    } catch {
      return this._default();
    }
  }

  _save() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.stats));
    } catch {
      // Ignore storage quota / privacy mode errors
    }
  }

  bestFor(modeId) {
    switch (modeId) {
      case 'STACK': return this.stats.bestStack;
      case 'GOOF': return this.stats.bestGoof;
      case 'ZEN': return this.stats.bestZen;
      case 'BENGAL': return this.stats.bestBengal;
      default: return 0;
    }
  }

  markDiscovered(kindId) {
    if (!this.stats.discoveredIds.includes(kindId)) {
      this.stats.discoveredIds.push(kindId);
      this._save();
      return true;
    }
    return false;
  }

  recordRun(modeId, score, heightMeters, stackedCount) {
    if (modeId === 'STACK') this.stats.bestStack = Math.max(this.stats.bestStack, score);
    if (modeId === 'GOOF') this.stats.bestGoof = Math.max(this.stats.bestGoof, score);
    if (modeId === 'ZEN') this.stats.bestZen = Math.max(this.stats.bestZen, score);
    if (modeId === 'BENGAL') this.stats.bestBengal = Math.max(this.stats.bestBengal, score);
    this.stats.maxHeightMeters = Math.max(this.stats.maxHeightMeters, heightMeters);
    this.stats.totalStacked += stackedCount;
    this._save();
  }

  toggleSound() {
    this.stats.soundEnabled = !this.stats.soundEnabled;
    this._save();
    return this.stats.soundEnabled;
  }
}
