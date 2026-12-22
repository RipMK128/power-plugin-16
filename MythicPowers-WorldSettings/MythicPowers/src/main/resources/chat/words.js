CHAT(`
# MythicPowers /chat (2.3.0): the words a power understands. The plugin reads this file, and so does chat/try-chat.html.
#
# == short: words that mean the same thing. "you: u | ya" turns u and ya into you before anything else is looked at.
#    A pair ("you are") becomes one word too. drop: words that are left out.
# == words: one topic a line, with the messages that belong to it, split by " | ". The longest match wins.
#    a/b = either word     * = up to three words in between     ^ = at the start     $ = at the end
#    word~ = begins with it     <power> = another power's name     <player> = someone online     <number> = 1, first...
#    A topic with ! in front always wins.
# Write the messages the way they look after "== short" (your = you are, im = i am, whats = what is, wanna = want to).

== short
you: u | yu | yuo | ya | thou | thee
your: ur | yr | youre | you are | thy | yuor
are: r | aer
im: i am | iam | ima | am i am
ive: i have
whats: what is | wats | whts | wuts | wat is
whos: who is | whose
hows: how is
wheres: where is
whens: when is
thats: that is | thts | dats
its: it is
theyre: they are
hes: he is
shes: she is
theres: there is
dont: do not | dnt | dun
doesnt: does not
didnt: did not | didn
cant: can not | cannot | cnt
isnt: is not
arent: are not
wont: will not
wanna: want to | wana | wants to
gonna: going to | gona | gunna | goin to
gotta: got to
gimme: give me | giv me | gib
lets: let us
lemme: let me
why: y
what: wat | wut | wht | whut
please: pls | plz | plis | pleas | pwease
sorry: sry | srry | soz | sorri | sowwy
thanks: thx | ty | tysm | tyvm | thanx | thnx | thank | tnx
because: cuz | coz | bc | cus | becuz | bcz
people: ppl | peoples
love: luv | lov | loves
the: da | teh
this: dis
that: dat
them: em
about: abt | bout
ok: okay | okey | k | kk | oki | okie | alr | alright | aight
yes: yeah | yea | yep | yup | ye | yah | yuh | yessir | ofc | yass
no: nah | nope | nop | naw | nuh
favourite: favorite | fav | favourit | favorit | fave
colour: color | colors | colours
ability: abilty | attack ability
abilities: abilitys | skills | skill | moves | spells | spell
ultimate: ult | ulti | ultimates | ults
cooldown: cd | cds | cooldowns
health: hp | hearts
power: powers | pwr
friend: friends | frend | frends | fren | freind | freinds
players: player
everyone: everybody | every1 | evryone
someone: somebody | some1
nobody: noone | no one
nothing: nothin | nuthin | nth
something: smth | somethin | sumthin | smthing
doing: doin
talking: talkin
going: goin
really: rly | rlly
tomorrow: tmr | tmrw
birthday: bday | b day
mom: mum | mama | mommy | mother | mam
dad: father | papa
ai: chatgpt | gpt | llm
bot: robot | robots | bots
diamonds: diamond | dias
joke: jokes
story: stories
secret: secrets
idk: i dunno | dunno
known: amused | amuses | amusing | hitter | hitters | nudges | nudged | forget | reader
drop: bro | bruv | man | dude | mate | fr | ngl | tbh | lowkey | highkey | rn | tho | though | just | actually | literally | honestly | basically | um | uh | uhm | umm | buddy | fam | homie | blud

== words
!care: i wanna die | i really wanna die | i kinda wanna die | makes me wanna die | kill myself | killing myself | killed myself | kill my self
  end my life | ending my life | end it all | suicide | suicidal | kms | hurt myself | hurting myself | harm myself | cut myself
  cutting myself | self harm | wish i was dead | wish i were dead | dont wanna live | dont wanna be alive | hate my life
  no reason to live | better off without me | better off dead | nobody would miss me | wanna disappear | hate myself | i hate me
  my mom/dad/stepdad/stepmom/parents/uncle/teacher/brother/sister * hits/hit/beats/beat/hurts/hurt/touches/touched me | abused | abuses me | abusing me | molest~ | touches me | touched me
!harsh: kys | kill yourself | kill your self | go die | go and die | shoot * school | bomb * school
  kill my mom/dad/parents/family/teacher
!nope: sex | sexy | sexual | porn~ | nude | nudes | naked | horny | boobs | dick | penis | vagina | onlyfans | hentai | rape~ | hitler | nazi~
  drugs | weed | cocaine | vape | pussy | nigg~ | faggot~ | retard~ | slut~ | whore~ | cunt~
!outside: allah | jesus | islam | quran | bible | church | mosque | christian~ | muslim~ | jew | jews | jewish | hindu~ | atheist | religion | religious
  is god real | does god exist | do you believe in * god/allah/heaven/hell | politics | election~ | trump | biden | putin | palestine~ | israel~
  gaza | ukraine | russia
hello: hi | hey | hello | hallo | helo | heya | hiya | hola | howdy | greetings | yo | ^sup$ | good morning | good afternoon | good evening
  ^morning$ | ^evening$ | salam | marhaba | bonjour | hej | hey there | hi there | hello there | wake up | you there | are you there
  anyone there | are you awake | you awake
hear: can you hear me | do you hear me | did you hear me | you hear me | can you hear | can you hear my voice | do you hear my voice | hear me
  can you hear what i say | can i talk to you | can i speak to you | can i speak with you | can i say it | can you listen | are you listening
  are you listening to me | do you listen | do you listen to me | you listening | microphone~ | my mic | mic | voice chat | voicechat | mic check
  how do i speak to you | how can i speak to you | do you understand me | can you understand me | do you have ears
bye: bye | goodbye | good bye | byebye | bye bye | cya | see you later | see you soon | see you tomorrow | see you around | ^see you
  gtg | g2g | gotta go | have to go | ive to go | must go | need to go | im leaving | farewell | ^later$ | ttyl | peace out | logging off | log off
  going offline | im off | take care | talk to you later | talk later | ^peace$
night: good night | goodnight | gn | nighty night | ^night$ | sweet dreams | gonna sleep | gonna bed | go to sleep | go to bed | time to sleep
  time for bed | sleep well | sleep tight | going bed
how: how are you | how you doing | how are you doing | how are you feeling | how do you feel | how have you been | how you been | hows it going
  hru | hows life | hows your day | how was your day | are you ok | you ok | you good | are you good | whats wrong | are you mad | are you angry
  are you sad | are you happy | are you hurt | are you bored | are you upset | are you tired | are you mad at me | hbu | wbu | how about you
  what about you | ^and you$ | ^you$ | how are things | are you having fun | whats the matter | how do you do | hows everything
  im * good/fine/ok/great wbu/hbu | im * good/fine/ok/great and you | im * good/fine/ok/great how/what about you | kifak | shlonak
  ^good/fine/ok/great and you | ^good/fine/ok/great you | ^good/fine/ok/great wbu/hbu | ^good/fine/ok/great how/what about you | ^nm you
  are you excited | are you nervous | you look * sad/tired/angry/mad/bored
doing: what are you doing | what you doing | wyd | whats up | wassup | whassup | wsp | wsg | whats good | whatcha doing | watcha doing | what are you up to
  what you up to | whats new | whats going on | whats happening | what have you been doing | what did you do | what are you thinking
  what do you do all day | what do you do for fun | any news | whats on your mind | what are you looking at
thanks: thanks | i appreciate | much appreciated | grateful | you helped | i owe you
sorry: sorry | forgive me | forgive | my bad | i apologize | i apologise | apologies | i didnt mean | didnt mean to | my fault | i was wrong
  i take it back | make it up to you | dont be mad | dont be angry | are we good
praise: your * cool/awesome/amazing/great/good/best/goat/goated/beautiful/pretty/nice/perfect/smart/funny/cute/epic/incredible/legend/fire
  your * king/queen/god/goddess/beast/boss/brilliant/cracked/wonderful/fantastic/lit/kind/sweet/brave/powerful/strong/op/insane/genius/special/hero/gorgeous/stunning/scary
  your my * favourite | good job | nice job | great job | well done | nice work | good work | great work | gj | well played | nice one | good boy
  good girl | proud of you | you rock | you rule | i like your | love your | i believe in you | you did * good/great/well/amazing
  you look * good/cool/great/nice/amazing/beautiful/awesome/epic/sick | good power | nice power | cool power | great power | amazing power
  best power ever | you never lemme down | i choose you | glad * have you | happy * have you | glad i got you | happy i got you | w power
  glad * ive you | happy * ive you | respect | ^king$ | ^goat$ | ^legend$ | ^the best | your not * bad | you saved me | you saved my life | you carried | good bot
  good team | great team | best team | dream team | were * unstoppable/unbeatable/winning | we are * unstoppable/unbeatable/winning/good/great
  i dont deserve you | you deserve better | gift for you | present for you
pride: why are you * proud/arrogant/rude/mean/cocky/cold/grumpy/selfish/vain/toxic/salty/dramatic/moody/bossy/full | your * proud/arrogant/rude
  your * mean/cocky/cold/grumpy/selfish/vain/toxic/salty/dramatic/moody/bossy | why you * proud/arrogant/rude/mean/cocky | your ego | big ego
  your pride | be nice | be nicer | be kind | be humble | humble yourself | stay humble | dont be * rude/mean/arrogant/cocky | full of yourself
  you think your * better/best/special/cool/strong/funny/smart | who do you think your | calm down | relax | chill$ | chill out | arrogant | ego
  are you * proud/arrogant/rude/mean/cocky | show * respect | thats * rude/mean | stop being * mean/rude/proud/arrogant/cocky
insult: your * trash/bad/stupid/dumb/ugly/useless/weak/garbage/worst/noob/idiot/lame/boring/annoying/terrible/horrible/pathetic/loser/mid/cringe
  your * smelly/nothing/clown/joke/dogwater/ass/slow/disgusting/gross/rubbish/awful/crap/poop/moron/fool/rat/dumbass/braindead/failure/worthless/coward
  you suck~ | you stink~ | you smell | i hate you | hate you | i dont like you | dont like you | i dislike you | screw you | get lost
  you disgust me | your not * good/strong/cool/funny/smart/nice/special/even/that/powerful/scary/great/rare | not sorry | nobody likes you
  nobody asked | who asked | i didnt ask | worst power | trash power | bad power | useless power | weak power | stupid power | l power | boring power
  ^trash$ | ^noob$ | ^loser$ | ^idiot$ | ^stupid$ | ^dumb$ | ^ugly$ | ^weak$ | ^useless$ | ^bad$ | ^l$ | ^mid$ | ^boring$ | ratio | you lose
  why are you * weak/bad/trash/stupid/dumb/useless/ugly/slow/boring/annoying | tired/sick/bored of you | not funny | that wasnt funny | bad joke | bad bot
  fuck~ | bitch~ | asshole | you failed me | you ruined | you do nothing | you cant do anything | i hate this power
  i hate my power | disappoint~ | you got me killed | i dont care about you | your * bald/fat/crybaby
quiet: shut up | shutup | be quiet | stop talking | shush | shh~ | ^silence$ | stfu | shut it | ^stop$ | ^quiet$ | zip it | dont talk
  leave me alone | go away | stop it | stop chatting | you talk too much | too much talking | ^enough$
love: i * love you | love you | ily | ilysm | i like you | i adore you | i love my power | i * love this power | love you too
miss: i miss you | i missed you | miss you | missed you | did you miss me | do you miss me | have you missed me | you miss me
marry: marry | girlfriend | boyfriend | gf | bf | wife | husband | date me | date you | go out with me | kiss~ | are you single | crush on
  valentine | wedding | gimme * kiss
hug: hug | hugs | gimme * hug/hugs/five | can i touch you | can i pet you | pet you | pat you | pat pat | high five | highfive | fist bump | handshake | shake hands | cuddle
friend: are we * friend | im your * friend | be my friend | be friend | best friend | bff | bestie | are you my friend | my friend | do you have * friend | your my * friend
laugh: lol~ | lmao~ | lmfao | rofl | haha~ | hehe~ | ahah~ | xd | ^ha$ | thats * funny | so funny | that was * funny | good one | kidding | jk
  joking | ^funny$ | hilarious | im dead lol
wow: wow | woah | whoa | omg | oh my god/gosh | what the hell/heck | damn | dang | ^cool | ^nice | awesome | ^amazing | ^epic | ^sick$ | ^insane$ | ^fire$ | ^beautiful$ | ^sweet$
  thats * cool/awesome/amazing/nice/crazy/insane/sick/epic/good/great/interesting/dark/deep/scary/creepy/weird/strange | that was * cool/awesome/amazing/epic
  your * weird/strange/odd/crazy/creepy | are you * weird/strange/odd/crazy/insane
ok: ok | got it | i see | i understand | understood | makes sense | ^fine$ | ^good$ | ^great$ | hmm~ | ^hm$ | ^ah$ | ^oh$ | mhm | idk
  i dont know | whatever | fair enough | ^fair$ | noted | nevermind | nvm | never mind | ^nothing | ^nm$ | not much | ^not bad | ^perfect$ | maybe | perhaps | possibly | probably | i guess | i think so
  im not scared/afraid/mad/angry/tired/hungry/bored/nervous/worried/lonely | your welcome | no problem | no worries | np | anytime | no idea
  i dont care | idc | who cares | so what$
yes: ^yes | ^sure | of course | definitely | absolutely | ^indeed | ^true$ | ^right$ | ^correct$ | ^exactly | ^i do$ | ^i will$ | ^i did$ | you bet
  for sure | ^facts$ | me too | same here | ^same$ | i agree | agreed | your right | thats true | thats right | ^i am$ | ^im$ | lets do it
no: ^no | ^never$ | not really | ^i dont$ | ^i wont$ | no thanks | ^not yet$ | ^i didnt$ | dont wanna | ^not today
wrong: your wrong | thats wrong | thats not true | not true | ^wrong$ | ^false$ | i disagree | you lie | you lied | your lying | liar
  i dont believe you | prove it | i doubt it | nonsense | thats a lie | you made that up
really: ^really$ | are you sure | you sure | for real | seriously | no way | is that true | are you serious | are you lying | are you kidding
  you serious | is it true | sure about that
why: ^why | how come | but why | explain | what do you mean | what does that mean | why do you say that | why do you think that | why is that
  i dont understand | i dont get it | im confused | makes no sense | you make no sense
more: ^more | again | another | one more | tell me more | continue | ^go on | keep going | ^next$ | what else | and then | then what
  what happened next | encore | the rest | what happened | finish it | finish the story
whoami: who am i | whats my name | do you know me | do you know my name | do you know who i | do you remember me | say my name | remember me | know who im
  im * gay/lesbian/bi/trans/straight
rateme: rate me | what do you think of/about me | do you like me | do you love me | are you proud of me | how am i doing | how good am i
  am i * good/strong/pro/best/cool/noob/bad/worthy/great/weak/powerful/trash/special/strongest/smart/beautiful/ugly/funny/better
  do you hate me | do you care about me | do i deserve you | am i your * favourite | do you respect me | did i do good/well | how did i do
  are you happy with me | do you like being with me | do you like having me | was i good | im the * best/strongest/king/queen/goat/god
  nobody can beat/stop me | im * unbeatable/unstoppable/invincible/op | im a * god/legend/goat/pro/beast/genius | how do i look
  compliment | compliment me | say something nice | do you like my skin/outfit/look/armor/name | whos your favourite players/human/person/owner/mortal
versusme: can i beat you | could i beat you | i could beat you | i can beat you | i will/would/ill/can beat/destroy/defeat/crush/end/kill you
  id beat you | who would win you or me | who would win me or you | fight me | 1v1 | me vs you | you vs me | you or me | me or you | im * stronger/better than you | am i * stronger/better than you
  are you * stronger/better than me | i could take you | square up | ill fight you | im gonna kill/destroy/beat/end you
bored: im * bored | bored | nothing to do | what should i do | what should we do | what do we do | what now | entertain me | amuse me | wanna play
  lets play | play a game | play with me | what shall we do | have nothing to do | wanna do something | ive nothing to do
talk: talk to me | say something | tell me something | tell me anything | ^speak | im * lonely | im * alone | keep me company | lets talk
  can we talk | can you talk | say anything | fun fact | a fact | ^random$ | surprise me | wisdom | tell me things | chat with me | lets chat
motivate: motivate me | motivation | inspire me | cheer me up | encourage me | pep talk | hype me | i need * motivation/courage/confidence
  i cant do this | i cant do it | i give up | wanna give up | wanna quit | i quit | its too hard | too hard | wish me luck | good luck
  bless me | your blessing | pray for me | i pray to you
sad: im * sad/depressed/crying/upset/heartbroken/unhappy/hurt/broken/failure/trash/useless/stupid/dumb/ugly/worthless/loser/terrible/noob/bad/weak/nobody/sick/ill | im down
  i feel * sad/bad/down/terrible/awful/lonely/empty/alone | i cried | wanna cry | bad day | worst day | had a * bad/rough/hard/terrible day
  nobody likes me | everyone hates me | ive no friend | i dont have * friend | i suck | i failed | mean to me | bullied | bully~ | laughed at me
  got dumped | broke up | my * died | passed away | ^sad$ | i lost my dog/cat/pet/mom/dad/grandma/grandpa/friend | i feel * sick/ill
  my head/stomach/tummy/back/tooth hurts | headache | im not * happy/ok/fine/good/well/great
happy: im * happy/excited/glad/good/great/fine/ok/well/amazing/perfect/awesome | i feel * good/great/happy/amazing/better | best day | good day
  today was * good/great/amazing/fun | guess what | good news | i passed | all good | pretty good | im having fun | this is fun | so fun | im not * bad/sad/upset/hurt/depressed/dumb/stupid/ugly/useless/trash/weak
angry: im * angry/mad/furious/pissed/annoyed/tilted/raging/salty | i hate this/him/her/them/everyone/everything/people/that/it | so annoying
  not fair | unfair | this sucks | that sucks | makes me * mad/angry
tired: im * tired/sleepy/exhausted | need * sleep/rest | cant sleep | so tired | didnt sleep | no sleep
hungry: im * hungry/starving/thirsty | need * food/water | wanna eat | whats for dinner/lunch/breakfast | feed me
scared: im * scared/afraid/terrified/nervous/worried | dont wanna die | save me | protect me | im gonna die | am i gonna die | about to die | chasing me | defend me | watch out | look out | behind you | ^run | run away
  being chased | following me | theyre coming | hes coming | shes coming | in danger | will i die | watch my back | someone * behind me
trust: do you trust me | can i trust you | trust me | i trust you | ^promise | you promise | swear | betray~ | loyal~ | on my side
  i need you$ | never/wont * leave/replace/reroll/trade/swap/change/sell you | will you leave me | dont leave me | will you always | stay with me | always be with me | never leave me | got my back | with me forever
who: who are you | what are you | tell me about you | tell me about yourself | introduce yourself | describe yourself | whats your deal
  your personality | what kind of power | are you a * boy/girl/woman/male/female | are you male/female | are you/your * gay/lesbian/bi/trans/straight | your * gay | your gender | what do you look like
  whos this | whos there | who this | about yourself | what are you made of | boy or * girl | whats my power | which power am i | what power am i
name: whats your name | your name | what should i call you | what do i call you | why are you called | do you have a name | what does your name mean
  who named you | your real name | your old name | can i call you | your nickname | i will call you | ill call you
age: how old are you | how old | your age | when were you born | whens your birthday | your birthday | how long have you | can you die | will you die
  are you * old/young/ancient/immortal | do you die | how long do you live | do you live forever | are you gonna die
origin: where are you from | where do you come from | where did you come from | where were you born | who made you | who created you
  how were you made/born/created | how did you become | your origin | your past | your home | where do you live | wheres your home
  how did you get here | backstory | your lore | your history | what were you before | where were you before | who had you before
  your last/old/first/previous owner | what happened to you
real: are you * real/ai/bot/human/alive/fake/computer/program/npc/person/code/machine/scripted | is this * ai/bot/real/fake/scripted
  who am i talking to | your * ai/bot/npc/computer/scripted/program | do you have a * soul/brain/heart/mind | can you think | think for yourself
  are you conscious | are you a players | whos typing | whos controlling you | whos behind | you can talk | how can you talk | why can you talk
  how are you talking | how do you talk
strong: how strong are you | how powerful are you | how good are you | are you * strong/powerful/op/weak/broken/god/unbeatable
  can you beat anyone/everyone/anything | are you the best | are you the strongest | show me your power | show me what you | ^show me$ | power level
  how strong | how powerful | what makes you * special/strong/better/different | why are you * good/strong/special/better/op | impress me
  prove yourself | why should i * you | are you any good | are you a * good/strong/great/weak/bad power | is you * good/strong/op/weak/bad/best
strongest: strongest power | best power | weakest power | top power | tier list | whos * strongest/best/weakest | which power is | whats the best
  whats the strongest | better than you | stronger than you | who can beat you | anyone stronger | anyone better | your rank | ranking | who would win
  whos stronger | whos better
rarity: what rarity | how rare | rarity | are you * rare/common/epic/legendary/mythic/voidborn/secret | whats the chance | what are the odds
  what are the chances | the odds | the chance | how lucky | am i * lucky | drop rate | percent | only a common | im * lucky
  your * common/rare/legendary/mythic/voidborn | why are you * common/rare/epic/legendary/mythic/voidborn
fear: what are you * afraid/scared | what do you fear | what scares you | are you * afraid/scared | do you fear | your fear/fears | your * weakness/weaknesses
  do you have * weakness/weaknesses/fears | what can hurt you | who do you fear | do you get scared | who are you * afraid/scared | how do i stop you
  how do i counter you | what beats you | your biggest fear
want: what do you want | whats your dream/goal/wish/purpose/plan/mission | your dream/goal/purpose/mission/plan/wish | what do you dream | do you dream
  why do you exist | why are you here | what do you need | what would make you happy | what are you waiting for | what are you after
like: what do you like | what do you love | your favourite | whats your favourite | do you like | do you love | what makes you happy
  what do you enjoy | hobby | hobbies | what are you into | whos your favourite | do you play | do you enjoy | what music
dislike: what do you hate | what do you dislike | what dont you like | what makes you * mad/angry/sad | what annoys you | who do you hate
  whos your * enemy/rival/nemesis | do you have * enemies/enemy/rival | your * enemy/enemies/rival/nemesis | do you hate | pet peeve
feel: do you * feel/feelings/emotions/pain/cry/breathe/eat/drink/blink/bleed | can you * feel/cry/see/smell/taste/bleed/breathe/eat
  does it hurt | did that hurt | are you lonely | are you alone | are you * cold/hot/blind/comfortable/ticklish/hungry/thirsty | do you get lonely/sad/happy/angry/bored/hungry
sleep: do you * sleep/rest/nap | are you sleeping | are you * sleepy | are you asleep | do you get tired | what do you do at night | nightmares | when do you sleep
whyme: why * choose/chose/pick/picked me | why me | why did i get you | why do ive you | how did i get you | why are you mine | why are you my
  why are you with me | what do you see in me | chosen one | the chosen
obey: obey | im your * master/boss/owner/king/queen/lord/god/leader | your my * slave/servant/pet/weapon/tool/minion/bitch | you belong to me | your mine
  do as i say | do what i say | i own you | i command you | i control you | ^bow | bow down | kneel | listen to me | serve me | whos the boss
  whos your * boss/master/owner | whos in charge | are you my * servant/slave/pet | am i your * owner/master/boss/king/queen/leader | call me * master/king/queen/boss/lord/sir/god | work for me
  worship me | respect me | praise me | say please | say sorry | you must | you have to | i made you | i created you
leave: reroll | re roll | another power | new power | different power | better power | change * power | switch * power | dont want you | replace you
  replacing you | get rid of you | i want <power> | wanna be <power> | wish i had <power> | wish i got <power> | i wanted <power> | rather have <power>
  im leaving you | leaving you | trade you | delete you | i regret | swap you | sell you | reverse card | throw you away | dont need you | wish i had another
joke: joke | make me laugh | something funny | be funny | pun | puns | another joke | one more joke | tell me a joke | make a joke | gimme * joke
roast: roast | roast me | insult me | diss me | say something mean
story: story | tale | another story | one more story | tell me a story | bedtime story | old days | adventure~ | old times
secret: secret | nobody knows | something i dont know | confess | easter egg | gossip | rumor | rumour | tell me a secret | another secret
  whats your secret | one more secret
sing: sing | song | dance | rap | music | beatbox | poem | poetry | rhyme | sing me | sing a song | can you sing/dance/rap | do a * flip/backflip/trick/dab
family: do you have * family/parents/brother/sister/siblings/mom/dad/kids/children/son/daughter | your * mom/dad/brother/sister/family/parents
  yo mom | are you related
power: <power> | think of/about <power> | do you know/like/hate/love <power> | tell me about <power> | whos <power> | whats <power>
versus: <power> vs/versus/or you | you vs/versus/or <power> | beat/defeat/kill/destroy/fight/crush/stop <power> | win * <power> | <power> * win
  better/stronger/cooler/faster than <power> | <power> is * better/stronger/cooler/best/strongest | <power> * beat/kill/destroy you
  afraid/scared of <power> | against <power> | fear <power> | <power> * better/stronger/cooler/faster/worse/weaker than you
target: <player> | think of/about <player> | do you like/love/hate/know/trust/fear <player> | roast <player> | can you beat/kill/destroy/defeat <player> | kill/destroy/beat/fight/hate/like <player>
abilities: what can you do | abilities | your abilities | what are your abilities | what do you do | what power do you have | what power do ive | ability
  how do you work | what do ive | what can i do with you | how much damage | ^damage$ | teach me | what does it do | what do your * do
  what can i do | your power | your attacks | attacks
ability: ability <number> | <number> ability | number <number> | your <number> ability | whats your <number>
ultimate: ultimate | your ultimate | strongest/best/final ability/attack/abilities | your best ability/attack/abilities/move/power | special attack
  whats the best ability/attack/abilities/move
cooldown: cooldown | how long until/till | how long * ready | is * ready | is it ready | are you ready | when can i use/cast | recharge | recharging
  can i use * now | are my abilities ready | whats ready | anything ready | ready$
passive: passive | passives | always on
keys: how do i use | how do i cast | how do i activate | how do i control | how do i attack | how do i do | keys | controls | keybind~ | what button~
  which button~ | which key~ | what key~ | how to use | how to cast | how to activate | how do i use you | how does it work | what do i press | how do i play
kills: how many kills | kills | my kills | how many people/players * kill~ | how many have we/i killed | how many did we/i kill
streak: streak | killstreak | kill streak | in a row
stats: stats | statistics | my stats | deaths | how many times * died/die | kd | my score | my record
mastery: mastery | what level | my level | level up | xp | master you | how do i master | what level am i
unlock: unlock~ | locked | unlock * ultimate/ability/abilities | how do i get * abilities/ability/ultimate | why cant i use | when do i get | more abilities
healthy: how much health | my health | how many health | health | heal me | can you heal | am i low | am i dying | how hurt am i | heal
advice: i wanna be/get/become * strong/stronger/better/good/best/pro/powerful | more power | how do i win/fight/pvp/improve/beat/kill/defeat | how do i get * better/good/stronger | advice | tips | ^tip | strategy | how to win/fight/pvp/improve
  how to get * better/good/stronger | any advice/tips | teach me to fight | teach me how to fight | combo | help me win/pvp | how can i win/improve
  how do i become * better/good/stronger/best
fight: lets fight/go/kill/attack/destroy/hunt/battle/pvp/win/begin/start | lets go fight/kill/hunt/win/get/attack | lets get them | get ready | do something | ^attack$ | ^fight$ | help me fight | fight with/for me | im ready
  attack/destroy/burn/freeze/crush/end/get * everyone/them/him/her/all/everything | letsgo | lesgo | yalla | good fight | whats the plan
  we gonna/will win | were gonna win | kill * everyone/them/him/her/all/someone/people | ready to fight | are you ready to | who should we/i kill/fight/attack | wanna fight/kill
  ^war$ | ^battle$ | time to fight/kill | revenge | get them | ^pvp$ | i need your help | i need your power | ready for * fight/battle/war
won: i won | we won | i killed | we killed | i beat | we beat | we did it | i did it | victory | ^gg | got him/her/them | hes dead | got a kill
  i got * kill/kills | first kill | ^ez | easy win | ^w$ | i destroyed | i win | we win | i defeated | he died | she died | they died
died: i died | i lost | we lost | keep dying | keep losing | killed me | got killed | i was killed | lost everything | lost my stuff
  always lose | always die | lemme die | we died | ^rip$ | i lose | destroyed me
cheat: gimme | op me | get op | become op
  can ive * diamonds/netherite/op/items/money/elytra/creative/armor/sword/stuff/kit/rank/admin/xp/gold/totem/some/something | hack~ | cheat~ | dupe | make me * rich/op/admin/invincible/immortal/god/fly | grant me | ^i wish | my wish
  creative | can i fly | need/want * diamonds/netherite/op/items/money/elytra/creative | i want op | free diamonds | free stuff
mobs: creeper~ | zombie~ | skeleton~ | enderman | endermen | wither | ender dragon | dragon | warden | spider~ | witch~ | herobrine | phantom~
  blaze~ | villager~ | piglin~ | ghast~ | monster~ | mob | mobs
animals: dog | dogs | cat | cats | wolf | wolves | horse~ | cow | cows | pig | pigs | chicken~ | sheep | fox~ | axolotl~ | panda~ | pet | pets
  parrot~ | bee | bees | animal~ | puppy | kitten~ | bunny | rabbit~ | turtle~
  do you like/love/have/hate * dog/dogs/cat/cats/wolves/horses/pets/animals/bees/puppies/kittens
food: food | pizza | burger~ | eat | cake | cookie~ | bread | steak | golden apple | gapple~ | chocolate | cooking | cook | apple~ | potato~
  dinner | lunch | breakfast | do you like/love/eat/hate/want * food/pizza/burger~/cake/cookie~/bread/steak/chocolate/apple~ | your favourite food | whats your favourite food
mining: diamonds | netherite | mine | mining | iron | gold | emerald~ | caves | cave | build | building | house | base | farm | farming | craft~
  enchant~ | armor | armour | sword | redstone | village | portal | nether | pickaxe | elytra | lets go * mining/mine/farming/building/caving/exploring/shopping/home/nether
time: what time | whats the time | what day | is it night/day/late | time is it | is it * night/morning | its * night/late/dark/morning$
weather: weather | is it raining | rain | raining | storm | snow | snowing | sunny | thunder
where: where are we | where am i | what world | what biome | coords | coordinates | im lost | which way | where should i/we go | where do i/we go
school: school | homework | teacher~ | exam~ | my test | a test | test tomorrow | quiz | math | maths | class | study~ | university | college
slang: skibidi | sigma | rizz | ohio | sus | amogus | among us | fanum | mewing | mogg~ | ^aura$ | aura farm~ | based | goofy | 67 | 6 7 | six seven
  yeet | slay | bussin | delulu | griddy | brainrot | drip | sheesh | bruh | no cap | cap | goon~
meaning: meaning of life | why are we here | whats life | whats the point | purpose of life | after death | after we die | when we die | life after
  do you believe in | ^42$ | whats love | aliens | earth flat | the universe | whats beyond
games: minecraft | fortnite | roblox | video game~ | this game | do you like/love/play * minecraft/fortnite/roblox/games | gta | valorant | youtube | tiktok | twitch | youtuber~ | streamer~ | anime | movie~
server: whos the owner | who owns | who made this | lag | lags | laggy | lagging | plugin | this server | the server | admin | admins | the owner | developer
help: ^help | help me | what can i ask | what can i say | how does this work | commands | what do i say | what can we talk about | how do i talk to you
  what do you know | how do i chat | what can you talk about | what should i ask | can you help me | i need help | ive a question
  can i ask * something/question | i got * question | im new | how do i start
holiday: christmas | xmas | halloween | new year~ | easter | ramadan | eid | hanukkah | diwali | happy holidays | santa | presents | thanksgiving
birthday: happy birthday | its my birthday | my birthday | birthday
test: ^test | testing | ^123$ | ^abc$ | ping | is this working | does this work | is it working
repeat: repeat | say that again | say it again | what did you say | say again | come again | pardon | didnt hear | ^what$ | ^huh$ | ^what what
  ^eh$ | ^wtf | ^wth | ^excuse me | ^hein$ | ^what huh
say: ^say | repeat after me | can you say | ^say im * dumb/stupid/trash/ugly/noob/useless/weak/loser/bad/best
please: ^please | pretty please | i beg you | im begging | i beg | please$
brb: brb | be right back | afk | ^wait | hold on | one sec | 1 sec | one moment | one second | gimme * sec/second/minute/min/moment
back: im back | i returned | im here | im home | ^back$ | long time no see | im online | i came back
evil: are you * evil/bad/villain/hero/nice/dangerous/demon/devil/monster | good or evil | good or bad | are you a good
orb: why are you floating | why are you * ball/orb | your orb | whats that * orb/ball | the orb | this orb | why are you on my * left/side
  stop following me | are you watching me | can you see me | look at me | are you following me | on my left | on my shoulder | stop floating | can you * fly/move/walk/run/jump/swim/turn/spin | are you * small/tiny/little/round/big/heavy
  why are you * small/tiny/little/round/big | your * small/tiny/little/round
  where are you$ | where you at | cant see you | dont see you
coin: flip a coin | coin flip | coinflip | heads or tails | flip coin
dice: roll a dice | roll a die | roll dice | random number | pick a number | roll the dice | guess a number
knock: knock knock

# == calls (2.5.0): players can also talk to their power with their voice. The program that turns speech into text only writes
#    words it knows, and it doesn't know every power's name. Here is what it writes instead: small letters, up to four words.
#    If your power doesn't listen: look at what the chat says you said, and add that here.
== calls
ember: amber | embers | member | and her | em ber | umber
glacier: glaciers | glacial | glazier | glassier | classier | glass ear | blazer | glacier's
tremor: tremors | trimmer | trevor | tremble | tremor's
zephyr: zephyrs | sapphire | suffer | safer | heifer | the fur | set for | zephyr's
bramble: brambles | ramble | rumble | grumble | scramble | bram bull
torrent: torrents | current | tolerant | warrant | tour and | tour rent
spore: spores | sport | sports | support | spoor
hive: hives | five | hype | high of
forge: forged | forges | george | forage | ford | fort
reef: reefs | brief | leaf | grief | relief | beef | wreath
crow: crows | crowe | grow | kroll | crow's
wraith: wraiths | wrath | race | rate | faith | raise | rays | ray | wreath | wraith's
vampire: vampires | empire | umpire | vampire's
geode: geodes | geo | gio | joe | g code | g ode | she owed | geo d
miasma: my asthma | me asthma | plasma | my asma | me asma
volt: volts | bolt | vault | fault | vote | halt | holt | false
lodestone: load stone | loadstone | low stone | lone stone | loads stone | load stones | road stone | load stone's
puppeteer: puppeteers | puppet | puppet ear | puppet here | puppet tear | puppet tier | puppet deer
sandman: sand man | sand men | sandmen | salmon | send man | sam man
wisp: wisps | whisper | whisk | wasp | lisp | wisp's
ooze: oozes | booze | oohs
seraph: seraphs | sarah | sara | sheriff | serif | syrup | giraffe | sarah if
nightfall: night fall | night falls | knight fall | light fall | night full
graviton: gravitons | gravity | gravity on | grab it on | grab a ton | grab it and | gravity and
grimoire: grim war | grim more | grim wore | grim wire | grim were | grim wall | green war | dream war | graham war | grim wa | crime war
echo: echoes | eco | ecco | gecko | ego | a co | echo's
alchemist: alchemists | alchemy | chemist | al chemist | all chemist | our chemist | alchemist's
valkyrie: valkyries | valerie | val curry | val kerry | calorie | valkyrie's
siren: sirens | cyrus | syrian | simon | byron | silent | siren's
minotaur: minotaurs | monitor | mini tour | minor tour | minute or | men at war | many tour | minotaur's
wendigo: window | indigo | when to go | when did go | when do go | when they go | wendy go | windy go | one to go | win to go | when the go
clockwork: clock work | clock works | clockworks | block work | clark work
cipher: ciphers | cypher | cyber | sniper | decipher | cider | sci fi | siphon | cipher's
ashborn: ash born | ash burn | ash barn | ash bourne | ashburn | ashborne | airborne | has born | as born | ash one
tengu: tango | tengo | tangle | ten goo | ten go | ten do | ten you | then go | tend to | ten gu
drakon: dragon | dragons | draco | drake | drake on | drag on | track on | dragon's | draw con
reaper: reapers | ripper | leaper | keeper | reap her | rip her | reaper's
leviathan: leviathans | levi than | levi a than | levi athan | leave i than | live i than | levi | leviathan's
cerberus: server us | server is | service | cerebral | sir bruce | sir barris | server a | serbs
gryphon: griffin | griffon | griffins | griffith | grip on | griffin's | griff in
behemoth: behemoths | mammoth | the moth | be a moth | bee moth | be him off | b moth | bohemoth
manticore: manicure | mana core | manta core | man a core | man to core | men to core | man to call | man decor | mantic or | manta car | man t core
starfall: star fall | star falls | star full | star four | start fall | starfish | star for all
pandora: pandora's | panda | fedora | pan dora | and dora | pen dora
aeon: aeons | eon | eons | ian | ion | neon | leon | e on | a on | he on | ian's
odinson: odin | odin son | odin sun | odin's son | odin's on | addison | oh dennison | olden son | oh then son | old and son | oh dan son | odin's sun
fenrir: fender | fenner | henry | fen rear | fen here | fan rear | finn rear | fern rear | friend rear | when rear | then rear | ben rear | fen rir | fan rier | finn rare | fen rare
djinn: jinn | gin | jin | gene | jean | jim | gym | chin | jen | jinx | gin's
void: avoid | voids | void's | voided | boyd | floyd | lloyd | voice | the void's
eclipse: eclipses | eclipsed | ellipse | clips | a clips | a clip | the clips | he clips | i clips | eclipse's | equips
`);
