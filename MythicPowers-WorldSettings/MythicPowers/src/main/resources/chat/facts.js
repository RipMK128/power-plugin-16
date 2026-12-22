CHAT(`
# MythicPowers /chat (2.3.0): the answers with facts in them. Every power gives these, with an opening of its own rarity
# in front of them ("open" in common.js, rare.js and so on). The words in { } are filled in by the plugin:
#   {a1} {a2} {a3} the power's abilities and {k1} {k2} {k3} the player's keys for them     {kills} {deaths} {streak} {best}
#   {mastery} {hp} {maxhp} {cooling} {ability} {info} {key} {next} {needs} {world} {xyz} {clock}

== all
abilities: My first ability is {a1}, my second is {a2}, and my ultimate is {a3}. Ask me about any of them by name.
  {a1}. {a2}. And when it has to end: {a3}. Ask me what one of them does.
ability: {ability}: {info} {key} to use it.
locked: {ability}: {info} It stays locked until you have {needs}. You have {kills}.
cooldown: Still recharging: {cooling}.
  Not yet. {cooling}.
ready: Nothing is on cooldown. Everything you have unlocked is ready.
  All of it is ready. Every bit.
passive: {passive}. {info}
nopassive: I have no passive. What you get from me is {a1}, {a2} and {a3}.
  No passive. {a1}, {a2} and {a3}: that is what I do.
keys: {k1} for {a1}. {k2} for {a2}. {k3} for {a3}. You can change them with /power keybinds.
kills: You have {kills}.
  {kills} so far.
kills0: You have no kills yet.
streak: {streak} in a row right now. Your best is {best}.
streak0: No streak right now. Your best is {best}.
stats: {Kills}, {deaths}, and your best streak is {best}.
mastery: Your mastery of me is level {mastery}. The highest is X.
mastery0: You have not reached the first level of mastery with me yet. It grows when we fight.
masteryoff: Mastery isn't counted on this server.
unlock: Next is {next}, at {needs}. You have {kills}.
unlocked: You have unlocked everything I have: {a1}, {a2} and {a3}.
health: You have {hp} of {maxhp} hearts.
healthlow: You have {hp} hearts left. Eat something, now.
timeday: It is day, about {clock}.
timenight: It is night, about {clock}. The monsters are out.
notime: There is no day and no night in this place.
rain: It is raining.
storm: It is storming. Listen.
clear: The sky is clear.
noweather: There is no weather in this place.
where: You are in {world}, at {xyz}.
hear: I hear your voice. Say my name first, then what you want. My answer comes here, and nobody else sees it.
  I can hear you. Say {power}, and then anything you like. While we're talking, you don't even need my name.
hearmod: I can read you, but not hear you. For that you need the mod Simple Voice Chat in your game, and a microphone.
hearmuted: Your voice chat is off or muted in your game. Turn it on, and I hear you.
hearoff: You told me not to listen. /chat mic on, and I hear you again.
hearnot: I can read every word you write. Your voice doesn't reach me here.
maths: That makes {answer}.
  {answer}.
zero: Nobody can divide by zero. Not even a Mythic.
coin: Heads. | Tails.
dice: {dice}.
pick: {pick}.
  I say: {pick}.

# These four are never in character and never a joke. Please leave them kind.
nope: No, we don't talk about that here. Ask me about something else. | Not that. Pick another topic, and I'm with you.
outside: That's bigger than this game, {player}. I leave it to you and the people you trust.
  I'm only a power in a game. That one is too important for me to have a say in it.
care: If you only meant the game, all is well. If you meant yourself: please tell somebody today, a parent, a friend, a teacher or a doctor. You can also call or text a helpline, and findahelpline.com lists them for every country. In danger right now? Call your emergency number. You matter more than any game, {player}.
harsh: Not that one, please. Words like that can really hurt somebody, even as a joke. Say something else, and we'll go on.
`);
