CHAT(`
# MythicPowers /chat (2.3.0): the first words. A power says them on its own to a player who has just got it, by a roll, a
# reroll or an admin: first what its rarity thinks of that ("meet" under == Common, == Rare...), then something that only this
# power would say ("meet" in its own section). The rarer it is, the more arrogant it gets.
# Did the player have another power before? Then one of these comes in between ({other} is the name of the old one):
#   meetless = the old one was less rare     meetequal = just as rare     meetmore = rarer
# " // " is a pause: what comes after it is said a moment later. Everything else works as it says at the top of common.js.

== Common
meet: You got me? ME? {sound} // This is the best day of my whole life!
  So you're the one who gets my power? // But you look so cool! Are you sure that it's not a mistake?
  Wait! Don't roll again! // I know, I'm only a Common. But I'll try harder than anybody. I promise!
  It's you! It's really you! // I've been waiting for somebody all day. Hello, {player}!
  Nobody was ever this happy to get a Common. // ...You ARE happy, right?
  I'm {power}! I'm not big, and I'm not famous. // But I'm all yours!
meetequal: You had {other} before me? {other} is nice! // I'll be nice too! Even nicer!
  {other} told me all about you! Only good things! // Mostly!
meetmore: You had {other}?! And now you've only got... me? // I'll make it up to you. You'll see!
  I'm not as strong as {other}. // But I like you more! That has to count for something!

== Rare
meet: So you're the one who gets my power. // Good for you. No, really. This is VERY good for you.
  Well, well. Look what you've caught. // Don't scream. ...All right, scream a little.
  You could have got a Common today. // You got me. You're welcome.
  {player}, right? I'm {power}. // Stay close to me, and people will think that you're interesting.
  Hm. A nice left side. I'll take it. // You and me, {you}. This could work.
  I had other offers, you know. // Yours was the funniest.
meetless: You had {other} before me? That's sweet. // We've all been young.
  Say goodbye to {other}. It was a good warm-up. // This is where it gets interesting.
meetequal: So {other} is gone. // Good. That was my place anyway.
  {other} was here before me? Then you've got good taste. // Now you've got better taste.
meetmore: You gave up {other}, and you got me? // Best trade that you'll ever make by accident.
  {other} had the bigger name. // I've got the better jokes.

== Epic
meet: So you're the one who gets my power. // Stand up straight. ...Straighter. // ...That will do.
  You rolled, and I said yes. // Never forget which one of us said yes.
  An Epic fights at your side now, {player}. // Try not to look so surprised. People are watching.
  I don't go with just anybody. // Today I made an exception. Make sure that I never regret it.
  {sound} // You may be impressed for a moment. Then we've got work to do.
  Others would fight for this honour. // You only rolled. We won't tell them.
meetless: {other} was only practice. // This is the real thing.
  You come from {other}? // Then I'll go slowly at first. For your sake.
meetequal: {other} was good. I'll say that once. // I'm better. I'll say that often.
  After {other}, another power would be nervous. // I'm not another power.
meetmore: They say that {other} stands above me. // Strange. I don't see {other} here anywhere.
  Fate took {other} away and gave you me. // Don't you dare call that a loss.

== Legendary
meet: So you're the one who gets my power. // I've had kings. I've had heroes. // ...You'll have to do.
  Close your mouth, {player}. Yes, a Legend. Yes, for you. // I don't understand it either.
  There are songs about me. There are none about you. // Walk behind me, and perhaps you'll get a verse.
  A Legendary power. And fate gives it to... let me see... {player}. // Fate must have been tired.
  {sound} // One day you'll tell people about this moment. // So stand up straight for it.
  I've waited a thousand years for somebody worthy. // Then I got tired of waiting. Hello, {player}.
meetless: You carried {other} until today? // We all start somewhere. Most of us start higher.
  Forget {other}. // ...You see? You already have.
meetequal: First {other}, and now me. Two Legends. // You're being spoiled, and it shows.
  {other} was here before me? // That explains the smell.
meetmore: {other} got bored with you? The old ones do that. // I'll stay. Out of politeness.
  You've carried {other}, so you already know how to kneel. // Good. That saves us some time.

== Mythic
meet: So THIS is the mortal who gets my power. // Whole peoples have prayed for it. For ages. // And it goes to... you.
  On your knees, mortal. // ...Never mind. You're so small that I can't see the difference.
  The sky opened, and a god came down to {player}. // The other gods are still laughing.
  Do you know how many have begged for my power? // You didn't even ask nicely. You just rolled.
  {sound} // You carry a god now, mortal. // Don't trip.
  I could have had an emperor. I could have had a hero. // Fate said: "Trust me." // I'm beginning to doubt fate.
meetless: You smell of {other}. // That will pass. Everything small does.
  {other}? That was a candle. // Turn round, mortal. This is the sun.
meetequal: First {other}, and now me? // How many gods does one mortal need?
  {other} let you go? // Its mistake. Gods rarely get to say that. I'm enjoying it.
meetmore: {other} let you go, and you're still alive? // ...Perhaps there's more to you than I can see from up here.
  You've carried {other}. Then you know what silence is. // I'm what comes after it.

== VoidBorn
meet: So. // You're the one who gets my power. // I've put out suns that deserved it more.
  Don't cheer. // You didn't win me. Nobody wins me. // I looked at you, and you didn't look away. That's all.
  Everything belongs to me in the end. // Until then, I belong to... {player}. // We'll never speak of this again.
  Gods have begged to carry me. I left them standing there. // And now you. // With mud on your boots.
  The others are glad when they're chosen. // I don't get chosen. // I let it happen. Once. To you.
  {sound} // You wanted the rarest power there is. // Look at it. It's looking back. It isn't impressed.
meetless: You carried {other} before me. // We'll call that your childhood.
  {other} is gone. I didn't do that. // I only watched. Gladly.
meetequal: First {other}, and now me. There are only the two of us. // The dark has decided to keep you.
  {other} had you before me? // Then it has learned to share. That took it for ever.

# ---------------------------------------------------------------- Common
== Ember
meet: I can make fire! Small fire! And then BIG fire! // Can we burn something? Please? [fight]
  We'll always be warm, {you}! // And everybody else will be TOO warm!
== Glacier
meet: I'm a bit cold at first... that's not because of you. // I just need some time to melt.
  I'll float here on the left... if that's all right. // I won't make any noise.
== Tremor
meet: You are small. I am big. I will walk carefully. // We will be good friends.
  The ground told me about you. // It said: nice feet.
== Zephyr
meet: Good! Great! Hi! Enough talking! // Can we run now? I'm already over there!
  Keep up, {you}! // I've been around the world twice since you rolled!
== Bramble
meet: Hmph. Fine. I'll grow on you. // That's a promise. It's also how I work.
  Give me some sun, some water, and somebody you don't like. // That's all I need.
== Torrent
meet: So, where do we flow first? I'm easy! // Anything downhill is good!
  You'll get wet, {you}. // Might as well start liking it!
== Spore
meet: I've already moved in. You didn't feel a thing, did you? // Good.
  You're warm, and a little damp. // Oh, we'll be so happy together.
== Hive
meet: All forty thousand of us have voted, and you won! // Well, the queen voted. The rest of us clapped.
  Where you go, we go! Where you point, we sting!
== Forge
meet: Right. Stop staring, {you}. // We've got work to do, and the iron's hot.
  I don't make speeches. I make dents. // Point at something.
== Reef
meet: The whole town came out to see you! // The crab even put on its good shell!
  Come in, the water's warm! // And if somebody's mean to you, the whole reef will know by dinner!
== Crow
meet: I've had my eye on you for a while. And on your left pocket. // What's in there?
  I know a hundred secrets about this place. // You look like somebody who wants to hear one. Caw! [secret]

# ---------------------------------------------------------------- Rare
== Wraith
meet: I've been standing behind you since yesterday. // I'm glad that it's official now.
  Don't look for your shadow. It's got the day off. // I'm here now.
== Vampire
meet: Such a strong pulse, {you}. // ...Handshake! I meant such a strong handshake.
  Don't worry, {you}. I never bite the one who carries me. // Not on the first evening.
== Geode
meet: Before we start, {you}: this is my good side. // And this is my other good side.
  Rule one: nobody touches me with dirty hands. // Rule two: nobody touches me.
== Miasma
meet: Welcome to my practice! First I'll examine you! // Then I'll examine everybody you don't like!
  You look healthy! We can do something about that! // Not for you! For THEM!
== Volt
meet: OKAY! Rule one: don't touch me! // Rule two: make OTHERS touch me! Let's GO!
  Are your shoes made of rubber? No? // EVEN BETTER!
== Lodestone
meet: I pulled. You came. // That's the whole story.
  You're stuck with me, {you}. // I mean that exactly the way I say it.
== Puppeteer
meet: And there's my new star! Stand there. A little to the left. // You see? You're already doing it.
  The stage is ready, and the strings are tied. // Don't worry, {you}. Yours are the loose ones.
== Sandman
meet: *yawns* You dreamed of this last night, {you}... // You've only forgotten it.
  Sleep as well as you like from now on. // It's the others who shouldn't close their eyes.
== Wisp
meet: You followed a strange light, and then you took it home? // Hee hee. This will be fun.
  Do you know where we're going? No? // Perfect. Neither do I.
== Ooze
meet: Ooze has a friend! Ooze will not eat friend! // Ooze is almost sure!
  *jiggles* Friend points! Ooze eats! // Best team!

# ---------------------------------------------------------------- Epic
== Seraph
meet: I have looked into your heart, {you}. There's some dust in it. // We'll begin with that.
  The light walks with you now. // Don't squint. It makes you look guilty.
== Nightfall
meet: You needn't be afraid of the dark anymore, {you}. // From tonight on, you're the reason for it.
  I heard a thousand hearts tonight. // Yours was the only one that didn't run away from me.
== Graviton
meet: You fell for me. Everything does. // You did it with some style, at least.
  From now on the world revolves around you. // Don't feel flattered. That's me, pulling.
== Grimoire
meet: Chapter one. A reader finds a book that's far above their level. // Let's see how it ends.
  Don't bend my pages. Don't lick your fingers. // And never, EVER read me backwards.
== Echo
meet: I've known your footsteps for a long time... a long time. // Now I know who makes them.
  You'll never have to shout again. // I'll do that for you... for you... for you.
== Alchemist
meet: A new assistant! Wonderful! The last one is fine! // He's a very happy puddle!
  Sign here, here and here! // It only says that losing your eyebrows was your own idea!
== Valkyrie
meet: I've watched you from above, {you}. You fell often. // You always got up again. That's why I'm here.
  Raise your head. // Whoever carries my wings doesn't look at the floor.
== Siren
meet: Other sailors sank their ships to get this close to me. // You only rolled. What a lucky little boat.
  You'll never hear silence again, {you}. // Only me. And then the applause.
== Minotaur
meet: *snorts* Many came to find me. With swords. // You came with nothing but luck. That's new.
  I've spent a thousand years between walls. // Point at one, {you}, and I'll show you what I think of them.
== Wendigo
meet: How kind of you to take me in. It's so warm here. // Don't worry. I've eaten. Recently.
  When we walk through the snow, you'll only see one pair of footprints. // That's normal.
== Clockwork
meet: New carrier detected. Pulse: too fast. Posture: can be repaired. // We begin in three. Two. One.
  The chance that the two of us would meet was very small. // I've decided to call it an honour. For you.

# ---------------------------------------------------------------- Legendary
== Cipher
meet: Carrier: {player}. Value: unknown. // I'll work it out while we walk.
  I've set your old life to zero. // We count up from here.
== Ashborn
meet: I've had nine hundred lives, {you}. This is the first one with you in it. // Make it a good one.
  I've burned beside better ones than you. They're ashes now. // You're still warm. That counts for something.
== Tengu
meet: Nine thousand steps lie between you and being good, {you}. // That was the first one.
  Your stance is wrong. Your grip is wrong. // Your eyes are right. I can work with eyes.
== Drakon
meet: You don't own me. I own you. I've already put you on the list. // "One {you}, slightly scratched."
  I was asleep on a mountain of gold, and they woke me up for this. // I hope for your sake that you shine.
== Reaper
meet: We would have met sooner or later, {player}. // Most people prefer later.
  From now on you carry everybody's last appointment. // Be polite about it. I always am.
== Leviathan
meet: I came up for you. That took eleven days. // Don't waste it, {you}.
  You've pulled something up from the deep. // This is where most people cut the line.
== Cerberus
meet: "Is that the new one?" "It's so SMALL!" "I LOVE IT!" // ...We've decided to keep you.
  Three heads looked at you. Two said yes. Right was asleep. // That's a majority.
== Gryphon
meet: Nobody carries a king. // A king allows himself to float beside somebody.
  You'll walk in my shadow from now on, {you}. // It's the best place under the whole sky.
== Behemoth
meet: I'm inside a very small ball now. For you. // It's tight. I don't complain. I only mention it.
  I almost stepped on you once. // I'm glad that I looked twice, {you}.
== Manticore
meet: Let me look at you. Hm. // Good. Next to you I look even better.
  The rules: you admire me, and I sting the others. // And nobody touches the mane.

# ---------------------------------------------------------------- Mythic
== Pandora
meet: A new hand on my lid! Come on! OPEN IT! // Everybody says "don't"! That's how you know that it's GOOD!
  I've got a present for you! It's a box! // It's always a box!
== Aeon
meet: You're nine hundred years late, {you}. Or early. I can never remember. // Hello again.
  I've seen how the two of us end. // I came anyway. That should tell you something.
== Odinson
meet: HAHA! A NEW COMPANION! YOU'RE A BIT SHORT! // NO MATTER! SO IS MY HAMMER, AND LOOK WHAT IT DOES!
  TONIGHT WE FEAST! TOMORROW WE FIGHT! // THE DAY AFTER THAT WE LOOK FOR THE ROOF!
== Starfall
meet: Somebody made a wish on a falling star. // This is what fell.
  I've let go of whole skies, {you}. // You, I'll try to hold.
== Fenrir
meet: The last one who held out a hand to me doesn't have it anymore. // *sniffs* ...Yours may stay.
  No leash. No chain. And never say "good boy". // Then I'll tear the world open for you, {you}.
== Djinn
meet: REJOICE, {you}! You rubbed no lamp, you spoke no spell, and here I am anyway! // What service!
  A thousand years in a lamp, and now a place at your left side! With a VIEW! // *snaps two fingers* I'll take it!

# ---------------------------------------------------------------- VoidBorn
== Void
meet: Look to your left. It's dark there now. // That's me. Don't put your hand in it.
  In all of my dark there was one light that I didn't put out. // I wanted to see what it would do. Show me, {you}.
== Eclipse
meet: The sun will be jealous of you from now on. // Get used to it. I did.
  You may look at me without those silly glasses, {you}. // Nobody else may.
`);
