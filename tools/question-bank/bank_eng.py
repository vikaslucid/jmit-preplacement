from qlib import B, I, A, q
LANG = "python"
# English for competitive exams (SSC, banking, state exams): six sections, six questions each. Concept questions: a teacher should review them.
SECTIONS = [
("grammar", "Grammar & Sentence Usage", [
 q(B,"Choose the correct word: She ___ to school every day.","goes",["go","going","gone"],"A singular subject (she) takes the -s form of the verb in the present simple."),
 q(B,"Choose the correct article: He is ___ honest man.","an",["a","the","no article"],"Honest begins with a vowel sound (the h is silent), so we use 'an'."),
 q(I,"Neither of the two boys ___ submitted the work.","has",["have","are","were"],"Neither is singular, so it takes a singular verb."),
 q(I,"He has been living in this city ___ 2015.","since",["for","from","by"],"We use 'since' with a point in time and 'for' with a length of time."),
 q(A,"If I ___ you, I would apologise.","were",["was","am","will be"],"In an unreal condition we use 'were' for every person."),
 q(A,"Hardly had he reached the station ___ the train left.","when",["than","then","while"],"'Hardly' and 'scarcely' go with 'when'. 'No sooner' goes with 'than'."),
]),
("vocab", "Synonyms & Antonyms", [
 q(B,"Choose the synonym of RAPID.","Quick",["Slow","Weak","Late"],"Rapid means fast, which is the same as quick."),
 q(B,"Choose the antonym of BRAVE.","Cowardly",["Bold","Strong","Fearless"],"Brave means courageous. The opposite is cowardly."),
 q(I,"Choose the synonym of ABUNDANT.","Plentiful",["Rare","Limited","Costly"],"Abundant means existing in large quantities."),
 q(I,"Choose the antonym of TRANSPARENT.","Opaque",["Clear","Visible","Thin"],"Transparent lets light pass through. Opaque does not."),
 q(A,"Choose the synonym of EPHEMERAL.","Short-lived",["Eternal","Powerful","Hidden"],"Ephemeral describes something that lasts only for a very short time."),
 q(A,"Choose the antonym of BENEVOLENT.","Malevolent",["Generous","Kind","Cheerful"],"Benevolent means wishing to do good. Malevolent means wishing to do harm."),
]),
("oneword", "One-word Substitutes & Idioms", [
 q(B,"One word for: a person who writes books.","Author",["Editor","Reader","Printer"],"An author writes books."),
 q(B,"What does the idiom 'a piece of cake' mean?","Something very easy",["Something sweet","A small gift","A difficult task"],"If a task is a piece of cake, it is very easy."),
 q(I,"One word for: a person who knows everything.","Omniscient",["Omnivorous","Omnipotent","Ominous"],"Omniscient means all-knowing. Omnipotent means all-powerful."),
 q(I,"What does 'break the ice' mean?","To start a conversation and ease the tension",["To break something cold","To end a friendship","To refuse an offer"],"It means to say or do something that makes people feel relaxed at a first meeting."),
 q(A,"One word for: the study of ancient human history through objects dug from the ground.","Archaeology",["Anthropology","Astrology","Geology"],"Archaeologists study human history through excavated remains."),
 q(A,"What does 'to burn the midnight oil' mean?","To work late into the night",["To waste fuel","To cook at night","To cause a fire"],"The phrase comes from the time when people worked at night by the light of oil lamps."),
]),
("errors", "Error Spotting & Sentence Correction", [
 q(B,"Choose the correct sentence.","He doesn't like tea.",["He don't like tea.","He not like tea.","He didn't likes tea."],"With he, she and it we use 'doesn't'."),
 q(B,"Choose the correct sentence.","I am good at maths.",["I am good in maths.","I am good on maths.","I am good with maths."],"The fixed phrase is 'good at' a subject or skill."),
 q(I,"Choose the correct sentence.","The news is good.",["The news are good.","The news were good.","The newses are good."],"News is an uncountable noun and takes a singular verb."),
 q(I,"Choose the correct sentence.","She is senior to me.",["She is senior than me.","She is senior from me.","She is senior of me."],"Senior, junior, superior and inferior are followed by 'to', not 'than'."),
 q(A,"Choose the correct sentence.","He insisted on going.",["He insisted to go.","He insisted for going.","He insisted at going."],"'Insist' is followed by 'on' plus an -ing form."),
 q(A,"Choose the correct sentence.","No sooner had he arrived than it began to rain.",["No sooner he arrived than it began to rain.","No sooner had he arrived when it began to rain.","No sooner did he arrived than it began to rain."],"After 'no sooner' we use the past perfect with inversion, then 'than'."),
]),
("prep", "Prepositions", [
 q(B,"He is afraid ___ dogs.","of",["from","at","with"],"The fixed phrase is 'afraid of'."),
 q(B,"She is good ___ singing.","at",["in","on","for"],"We say 'good at' an activity."),
 q(I,"He is fond ___ music.","of",["to","for","with"],"The fixed phrase is 'fond of'."),
 q(I,"I am looking forward ___ meeting you.","to",["for","at","on"],"After 'look forward to' we use the -ing form."),
 q(A,"He was accused ___ theft.","of",["for","with","about"],"We say 'accused of' a crime."),
 q(A,"She prefers tea ___ coffee.","to",["than","over","from"],"We use 'prefer ... to ...', not 'than'."),
]),
("spelling", "Spelling & Confusing Words", [
 q(B,"Choose the correct spelling.","Receive",["Recieve","Receeve","Receve"],"Remember: i before e, except after c."),
 q(B,"The dog wagged ___ tail.","its",["it's","its'","it"],"'Its' shows ownership. 'It's' is short for 'it is'."),
 q(I,"The medicine had a good ___ on him.","effect",["affect","affected","effected"],"'Effect' is usually a noun (a result). 'Affect' is usually a verb (to influence)."),
 q(I,"Choose the correct spelling.","Necessary",["Neccessary","Necesary","Necessery"],"One c and two s's: necessary."),
 q(A,"The ___ of the college addressed the students.","principal",["principle","principel","princeple"],"'Principal' is the head of a school. 'Principle' is a rule or belief."),
 q(A,"Choose the correct spelling.","Conscientious",["Concientious","Consciencious","Conscientous"],"It comes from 'conscience', and ends in -tious."),
]),
]
