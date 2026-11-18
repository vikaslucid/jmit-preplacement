from qlib import B, I, A, q
SECTIONS = [
("verbal", "Speaking Clearly", [
 q(B,"Which speaking habit makes you easier to understand?","Speaking at a steady pace with short sentences",["Speaking as fast as possible","Using many difficult words","Speaking very softly"],"Clear and calm beats fast and complex."),
 q(B,"What is a good way to structure a spoken answer?","Point, Reason, Example, Point",["Example only","Long background first, answer at the end","Answer with one word"],"The structure keeps you focused and the listener on track."),
 q(B,"What should you do if you did not understand a question?","Politely ask for it to be repeated",["Guess and answer anyway","Stay silent","Change the subject"],"Asking shows care, not weakness."),
 q(I,"You are nervous before a presentation. What helps most?","Practise aloud, and breathe slowly before you start",["Read every word from the slide","Skip the introduction","Speak quickly to finish sooner"],"Rehearsal and slow breathing reduce nerves."),
 q(I,"Which opening works best in a short self-introduction?","Your name, current course and one relevant strength",["Your full life story","Only your name","An apology for your English"],"Keep it relevant and brief."),
 q(I,"The interviewer says 'Could you elaborate?' What do they want?","More detail, ideally with an example",["That you stop talking","A yes or no","To end the interview"],"Add reasoning and a specific example."),
 q(A,"A listener looks confused during your explanation. What is the best response?","Pause, check understanding and explain it another way",["Repeat the same sentence louder","Continue without stopping","Tell them to read about it later"],"Adapt to the listener."),
 q(A,"Which is the strongest way to answer 'Why should we hire you?'","Match one or two of your skills with the job needs, with a short example",["List every subject you studied","Say you need the job","Say you are better than others"],"Relevance and evidence."),
 q(A,"Which filler habit should you reduce in speeches?","Repeating 'like', 'you know' and 'um' often",["Pausing for one second","Smiling","Using the listener's name"],"Pauses are better than filler words."),
]),
("listening", "Listening & Understanding", [
 q(B,"What is active listening?","Giving full attention and showing you understand",["Waiting for your turn to speak","Looking at your phone while nodding","Finishing the other person's sentences"],"It includes eye contact and short responses."),
 q(B,"What does paraphrasing mean when listening?","Repeating the idea in your own words to confirm it",["Repeating word for word","Changing the topic","Disagreeing politely"],"'So you mean the deadline is Friday?'"),
 q(B,"Which behaviour shows poor listening?","Interrupting often",["Taking short notes","Asking a clarifying question","Nodding"],"Interrupting signals you are not listening."),
 q(I,"A teammate explains a task quickly. What should you do to avoid mistakes?","Summarise it back and ask if you understood correctly",["Say 'okay' and work it out later","Ask someone else instead","Wait for a reminder"],"Confirming prevents rework."),
 q(I,"Why take short notes in a meeting?","To remember decisions and tasks later",["To look busy","To avoid listening","To write everything word for word"],"Keep key points, owners and dates."),
 q(I,"Someone is upset while telling you a problem. What helps first?","Listen without interrupting, then acknowledge their feelings",["Give advice immediately","Tell them it is not a big deal","Change the subject"],"People need to feel heard before they hear solutions."),
 q(A,"What is the difference between hearing and listening?","Hearing is automatic; listening needs attention and effort",["They are the same","Listening needs loud sound","Hearing needs training"],"Listening is a skill."),
 q(A,"In an interview you are given a long question with two parts. What is the best approach?","Note both parts and answer them in order",["Answer only the second part","Ask them to cut it short","Answer only the part you know"],"Missing a part loses marks."),
 q(A,"What is an open-ended question good for?","Encouraging detailed answers",["Getting yes or no answers","Ending a conversation","Testing memory"],"'How did you handle it?' invites detail."),
]),
("writing", "Emails & Written Communication", [
 q(B,"What makes a good email subject line?","Specific and short, like 'Application: Java Developer - Asha, BCA 2026'",["Hi","URGENT!!!","Please read"],"A reader should know the topic before opening."),
 q(B,"Which greeting is most suitable for a first email to a recruiter?","Dear Ms. Sharma,",["Hey!","Yo,","Hi bro,"],"Use a polite, professional tone."),
 q(B,"Which ending is professional?","Thank you for your time. Regards, Asha",["Bye","Reply fast","Ok thanks"],"End with thanks and your name."),
 q(I,"How long should a professional email be?","As short as possible while including everything needed",["At least one page","One word","Several pages so it looks serious"],"Busy readers value brevity."),
 q(I,"What should you check before sending an important email?","Spelling, the recipient, the attachment and the tone",["Only the font","Nothing","Only the length"],"A wrong recipient or missing file wastes time."),
 q(I,"Which style suits a resume bullet?","Starts with an action verb and shows a result",["A long paragraph","First-person story","Only job titles"],"'Built a quiz app used by 60 students.'"),
 q(A,"When is 'Reply All' appropriate?","Only when everyone on the thread needs your reply",["Always","Never","When you are angry"],"Avoid filling inboxes."),
 q(A,"You are angry about a message. What is the best step before replying?","Wait, then write a calm, factual reply",["Reply at once in capital letters","Forward it to everyone","Ignore all future messages"],"Written words last; cool down first."),
 q(A,"Which sentence is clearer?","Please send the report by Friday 5 pm.",["Send it ASAP if possible when free.","Report?","It would be nice to have it sometime."],"Clear action and deadline."),
]),
("body", "Body Language & Presentation", [
 q(B,"What does steady eye contact usually show?","Confidence and interest",["Anger","Boredom","Fear only"],"Without staring."),
 q(B,"Which posture looks confident in an interview?","Sitting upright and relaxed",["Slouching","Crossing arms tightly","Looking at the floor"],"Posture shapes impressions."),
 q(B,"What should you do with your phone during an interview?","Switch it to silent and keep it away",["Keep it on the table","Check messages","Keep the ringer on"],"Distractions look disrespectful."),
 q(I,"What is a good slide design?","Few words, large font and one main idea",["Full paragraphs","Tiny font to fit more","Many animations"],"Slides support you; they are not your script."),
 q(I,"What should you do in the first 30 seconds of a presentation?","Greet, state the topic and why it matters",["Apologise for being unprepared","Read the slide title only","Start with a joke always"],"Give the audience a reason to listen."),
 q(I,"How should you handle a question you cannot answer?","Say you do not know and offer to find out",["Make something up","Ignore it","Blame the question"],"Honesty builds trust."),
 q(A,"Your hands shake while presenting. What helps?","Hold a pen or rest your hands, and slow your speech",["Stop and leave","Speak faster","Hide behind the screen"],"Small anchors steady you."),
 q(A,"Video interview tip: where should you look?","At the camera for key points",["Always at your own face","At the ceiling","At your notes only"],"Looking at the camera feels like eye contact to them."),
 q(A,"Which body language shows you are listening?","Slight forward lean and nodding",["Turning away","Checking the clock","Tapping loudly"],"Show attention with posture."),
]),
]

from bank_soft2 import SC
SECTIONS = SECTIONS + SC["comm"]
