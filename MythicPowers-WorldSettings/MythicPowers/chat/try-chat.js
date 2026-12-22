'use strict';
// The second half of try-chat.html: made-up facts, the page itself, and a check of the text files.

// ---------------------------------------------------------------- facts (PowerChat.Now): in the game these are real
const GAME = {
  kills: 7, deaths: 3, streak: 2, best: 4, needs: [0, 5, 20], cooling: { 1: 6 }, passive: ['void', 'eclipse'],
  masteryOn: true, mastery: 2,
  hp: 8.5, maxhp: 10, sky: true, time: 9500, rain: false, storm: false, moods: true, players: ['Steve', 'Alex_99'],
};
const count = (n, what) => (n === 0 ? 'no' : n) + ' ' + what + (n === 1 ? '' : 's');

class Now {
  constructor(power, talk) { this.power = power; this.talk = talk; }
  players() { return new Map(GAME.players.map(name => [brain.bare(name), name])); }
  abilities() { return this.power.abilities; }
  moods() { return GAME.moods; }
  locked() {
    let next = 0;
    GAME.needs.forEach((need, i) => { if (need > GAME.kills && (!next || need < GAME.needs[next - 1])) next = i + 1; });
    return next;
  }
  now(topic, slot) {
    const g = GAME;
    switch (topic) {
      case 'ability': return g.kills >= g.needs[slot - 1] ? 'ability' : 'locked';
      case 'cooldown': return Object.keys(g.cooling).length ? 'cooldown' : 'ready';
      case 'passive': return g.passive.includes(this.power.id) ? 'passive' : 'nopassive';
      case 'kills': return g.kills ? 'kills' : 'kills0';
      case 'streak': return g.streak ? 'streak' : 'streak0';
      case 'mastery': return !g.masteryOn ? 'masteryoff' : g.mastery ? 'mastery' : 'mastery0';
      case 'unlock': return this.locked() ? 'unlock' : 'unlocked';
      case 'healthy': return g.hp <= g.maxhp * 0.3 ? 'healthlow' : 'health';
      case 'time': return !g.sky ? 'notime' : g.time >= 13000 && g.time < 23000 ? 'timenight' : 'timeday';
      case 'weather': return !g.sky ? 'noweather' : !g.rain ? 'clear' : g.storm ? 'storm' : 'rain';
      default: return topic;
    }
  }
  word(key, a) {
    const low = key.toLowerCase(), slot = Math.max(1, a.slot), g = GAME;
    const facts = {
      a1: () => this.power.abilities[0], a2: () => this.power.abilities[1], a3: () => this.power.abilities[2],
      k1: () => '[Shift + F]', k2: () => '[Shift + F ×2]', k3: () => '[Shift + F ×3]',
      ability: () => this.power.abilities[slot - 1], key: () => 'Hold Shift and press F',
      player: () => this.talk.nick ?? 'Sam', power: () => this.power.name,
      own: () => 'Ember', chance: () => '1.3%', info: () => '(What it does stands here in the game.)', passive: () => 'Its passive',
      kills: () => count(g.kills, 'kill'), deaths: () => count(g.deaths, 'death'), streak: () => count(g.streak, 'kill'),
      best: () => g.best ? count(g.best, 'kill') : '0',
      needs: () => count(g.needs[(a.topic === 'unlock' ? this.locked() : slot) - 1], 'kill'),
      next: () => this.power.abilities[Math.max(1, this.locked()) - 1],
      cooling: () => Object.entries(g.cooling).map(([s, left]) => this.power.abilities[s - 1] + ' (' + left + ' s)').join(', '),
      mastery: () => ['0', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X'][g.mastery],
      hp: () => g.hp, maxhp: () => g.maxhp,
      clock: () => (Math.floor(g.time / 1000) + 6) % 24 + ':' + String(Math.floor(g.time % 1000 * 60 / 1000)).padStart(2, '0'),
      world: () => 'the Overworld', xyz: () => '120, 64, -35',
    };
    const text = String(a.words[low] ?? (facts[low] ?? (() => '...'))());
    return key === low ? text : capital(text);
  }
}

// ---------------------------------------------------------------- the page
const $ = id => document.getElementById(id);
const talks = new Map();
const talkTo = id => talks.get(id) ?? talks.set(id, new Talk(id)).get(id);

function ask(id, message) {
  const talk = talkTo(id), facts = new Now(powerOf.get(id), talk);
  const a = message ? talk.answer(message, facts, Date.now()) : talk.poke(Date.now());
  return { a, facts };
}
/** The answer as plain text (also handy in the browser's console: hear('void', 'tell me a joke')). */
function hear(id, message) {
  const { a, facts } = ask(id, message);
  return a.line.replace(/\{([A-Za-z0-9]+)}/g, (_, key) => facts.word(key, a));
}

function add(...parts) {
  const div = document.createElement('div');
  div.append(...parts);
  $('log').append(div);
  $('log').scrollTop = $('log').scrollHeight;
  return div;
}
function span(text, look, colour) {
  const s = document.createElement('span');
  s.textContent = text;
  if (look) s.className = look;
  if (colour) s.style.color = colour;
  return s;
}
function show(id, a, facts) {
  const p = powerOf.get(id), parts = [span(p.sign + ' ' + p.name, 'name', p.colour), ' » '];
  a.line.split('*').forEach((piece, i) => {
    if (!piece) return;
    const text = piece.replace(/\{([A-Za-z0-9]+)}/g, (_, key) => facts.word(key, a));
    parts.push(i % 2 ? span('*' + text + '*', 'does') : text);
  });
  add(...parts);
}
/** The powers that speak: the chosen one, or one of every rarity. */
function speakers() {
  const id = $('power').value;
  return $('all').checked ? RANKS.map((_, rank) => rank === powerOf.get(id).rank ? id : any(POWERS.filter(p => p.rank === rank)).id) : [id];
}
function send(message) {
  speech++;
  add(span('You → ' + powerOf.get($('power').value).name + ': ' + (message || '(nothing)'), 'me'));
  speakers().forEach((one, i) => setTimeout(() => {
    const { a, facts } = ask(one, message);
    show(one, a, facts);
  }, 500 + i * 250));
}

/** What a power says when it hears the player's voice for the first time (2.5.0). This page has no microphone, so it only shows the line. */
function spoken() {
  speech++;
  add(span('You talk to ' + ($('all').checked ? 'them' : powerOf.get($('power').value).name) + ' for the first time', 'me'));
  speakers().forEach((one, i) => setTimeout(() => {
    const talk = talkTo(one);
    talk.voiced = false;
    show(one, talk.voice(), new Now(powerOf.get(one), talk));
  }, 500 + i * 250));
}

/** What a power says on its own to a player who has just got it (PowerChat.Speech). */
const heardFirst = new Set();
let mine = null, speech = 0;
function got() {
  const id = $('power').value, old = mine !== id && !$('all').checked ? mine : null, now = ++speech;
  mine = id;
  let at = 600;
  add(span('You just got ' + ($('all').checked ? 'a power of every rarity' : powerOf.get(id).name) + '!', 'me'));
  for (const one of speakers()) {
    const talk = talkTo(one), facts = new Now(powerOf.get(one), talk);
    for (const a of talk.meet(old, heardFirst)) {
      setTimeout(() => { if (now === speech) show(one, a, facts); }, at);
      at += Math.max(1300, 800 + a.line.length * 45);
    }
  }
}
function choose() {
  const p = powerOf.get($('power').value);
  document.documentElement.style.setProperty('--power', p.colour);
  $('pride').textContent = '■'.repeat(p.rank + 1) + '□'.repeat(5 - p.rank);
  $('nature').textContent = lines(p.id, 'nature')[0] ?? '';
}
RANKS.forEach((_, rank) => {
  const group = document.createElement('optgroup');
  group.label = LABELS[rank];
  POWERS.filter(p => p.rank === rank).forEach(p => group.append(new Option(p.sign + ' ' + p.name, p.id)));
  $('power').append(group);
});
$('power').addEventListener('change', () => { choose(); got(); });
$('form').addEventListener('submit', e => {
  e.preventDefault();
  const message = $('text').value.trim();
  if (message) send(message);
  $('text').value = '';
});
function button(text, press) {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = text;
  b.addEventListener('click', press);
  $('tries').append(b);
}
button('(get it again)', got);
button('(let it hear your voice)', spoken);
for (const one of ['hello', 'who are you?', 'tell me a joke', 'story', 'secret', 'what are your abilities', 'you are useless', 'sorry', 'are you stronger than Void?']) {
  button(one, () => send(one));
}
choose();
if (sections.size) {
  $('empty').remove();
  got();
}

// ---------------------------------------------------------------- mistakes in the text files
const BLANKS = set('player you power sound thing bad do home a1 a2 a3 k1 k2 k3 own name other otherrarity target chance ability info key needs '
  + 'kills streak best deaths cooling passive mastery next hp maxhp clock world xyz answer dice pick who');
const ANSWERS = set('ability locked cooldown ready passive nopassive abilities keys kills kills0 streak streak0 stats mastery mastery0 masteryoff '
  + 'unlock unlocked health healthlow timeday timenight notime rain storm clear noweather where maths zero '
  + 'coin dice pick care harsh nope outside hear hearmod hearoff hearmuted hearnot');
const OWN_TOPICS = 'nature you sound thing bad do home meet hello who origin how praise insult joke story secret fear want fight won died hug sleep huh';

/** The messages a rule is for: every word that fits once, with the others at their first choice. */
function samples(rule) {
  const word = w => w === '<power>' ? 'void' : w === '<player>' ? 'steve' : w === '<number>' ? '2' : w.replace('~', '');
  const some = rule.pieces.filter(p => p.any.length), out = [];
  some.forEach((piece, i) => piece.any.forEach((w, k) => {
    if (i && !k) return;
    out.push(some.map((p, j) => word(j === i ? w : p.any[0])).join(' '));
  }));
  return out;
}

function check() {
  const out = badLines.map(line => 'Not understood: ' + line);
  const asked = new Set(brain.rules.map(r => r.topic));
  const inCode = set('ultimate repeat care harsh nope outside');
  const shared = new Set([...asked].filter(t => !FACTS.has(t) && !inCode.has(t))
    .concat('open poke notyours forgive sulk callme punch huh huhq foreign obey voice'.split(' ')));
  for (const topic of ANSWERS) if (!has('all', topic)) out.push('facts.js has no "' + topic + '"');
  const used = new Set([...shared, ...asked, ...OWN_TOPICS.split(' '), ...'above below equal askplease sorryno meetless meetequal meetmore zero'.split(' ')]);
  for (const [name, entries] of sections.get('calls') || []) {
    if (!powerOf.has(name)) out.push('calls, ' + name + ': no such power');
    if (new Set(entries).size < entries.length) out.push('calls, ' + name + ': the same word twice');
    for (const e of entries) if (!/^[a-z']+( [a-z']+){0,3}$/.test(e)) out.push('calls, ' + name + ': nobody says this: ' + e);
  }
  for (const [section, topics] of sections) {
    if (section === 'words' || section === 'short' || section === 'calls') continue;
    const ofPower = powerOf.has(section), ofRarity = RANKS.includes(section);
    if (!ofPower && !ofRarity && section !== 'all') out.push('Unknown section: ' + section);
    for (const [topic, entries] of topics) {
      const where = section + ', ' + topic + ': ';
      if (topic.startsWith('about-')) {
        if (!powerOf.has(topic.slice(6)) || topic.slice(6) === section) out.push(where + 'no such power');
      } else if (section === 'all' ? !ANSWERS.has(topic) : !used.has(topic)) out.push(where + 'never used');
      if (!entries.length) out.push(where + 'nothing in it');
      if (new Set(entries).size < entries.length) out.push(where + 'the same line twice');
      for (const e of entries) {
        if (e.split(' // ').some(part => part.split('*').length % 2 === 0)) out.push(where + 'a * without its partner: ' + e);
        for (const [, key] of e.matchAll(/\{([^}]*)}/g)) if (!BLANKS.has(key.toLowerCase())) out.push(where + 'unknown {' + key + '}: ' + e);
        if (/[{}|\\]/.test(e.replace(/\{[A-Za-z0-9]+}/g, ''))) out.push(where + 'a stray sign: ' + e);
        const offer = /\[([^\]]*)]/.exec(e);
        if (offer && (!/ \[[a-z]+]$/.test(e) || !has(section, offer[1]) && !shared.has(offer[1]))) out.push(where + 'offers nothing: ' + e);
        if (section !== 'all' && e.length > 260) out.push(where + 'very long: ' + e);
      }
    }
  }
  RANKS.forEach((rarity, rank) => {
    const first = ['meet', 'meetequal', ...(rank > 0 ? ['meetless'] : []), ...(rank < 5 ? ['meetmore'] : [])];
    for (const topic of first) if (!has(rarity, topic)) out.push(LABELS[rank] + ' has no "' + topic + '"');
  });
  for (const p of POWERS) {
    if (!sections.has(p.id)) { out.push('No section for ' + p.name); continue; }
    for (const topic of OWN_TOPICS.split(' ')) if (!has(p.id, topic)) out.push(p.name + ' has no "' + topic + '"');
    for (const topic of shared) if (!has(p.id, topic) && !has(p.rarity, topic) && !has('all', topic)) out.push(p.name + ' has no answer for "' + topic + '"');
  }
  const players = new Set(['steve']);
  for (const rule of brain.rules) {
    for (const message of samples(rule)) {
      const heard = brain.listen(message, 'ember', players, []);
      if (heard.topic !== rule.topic) {
        out.push('"' + message + '" is ' + rule.topic + ' (' + rule.entry + '), but is taken for ' + heard.topic + ' (' + heard.by + '): ' + (heard.first || []).join(' '));
      }
    }
  }
  return out;
}
const problems = check();
$('problems').textContent = problems.length ? problems.length + ' mistakes in the text files:\n' + problems.join('\n') : '';
