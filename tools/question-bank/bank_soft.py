from qlib import B, I, A, q
SECTIONS = [
("time", "Time Management & Priorities", [
 q(B,"Which tasks should you do first?","Urgent and important ones",["Easy and unimportant ones","Tasks that others like","Tasks with the longest title"],"The urgent-important matrix puts these first."),
 q(B,"What is a deadline?","The date or time by which work must be finished",["A suggestion","A reward","A meeting"],"Plan backwards from it."),
 q(B,"What is a to-do list for?","Keeping track of tasks so nothing is forgotten",["Looking busy","Replacing your work","Impressing friends"],"Writing tasks frees your memory."),
 q(I,"You have three tasks due today. What should you do first?","List them, estimate time and start with the most important",["Start the easiest","Panic","Do them all at once"],"Prioritising prevents last-minute stress."),
 q(I,"What does 'multitasking' often do to quality?","Lowers it, because attention keeps switching",["Raises it","Has no effect","Makes tasks shorter"],"Focused blocks work better."),
 q(I,"You will be late for a meeting. What should you do?","Tell people early, apologise briefly and give a new time",["Say nothing and arrive","Cancel without telling","Blame traffic loudly"],"Early notice respects others' time."),
 q(A,"A task seems too large. What helps?","Break it into small steps with dates",["Wait until you feel ready","Do it all in one night","Ask someone else to do it"],"Small steps create progress."),
 q(A,"What is procrastination?","Delaying tasks that need to be done",["Planning in advance","Working too fast","Delegating"],"A first small step helps beat it."),
 q(A,"You are given a new urgent task while working on another. What is best?","Check priorities with your manager and agree what moves",["Drop everything silently","Ignore the new task","Do both badly"],"Communicate trade-offs."),
]),
("professional", "Professionalism & Workplace Etiquette", [
 q(B,"What does being punctual show?","Respect for other people's time",["Nothing","That you are rich","That you work fast"],"Be on time or early."),
 q(B,"Which dress choice suits a placement interview?","Clean, formal and comfortable clothes",["Beachwear","Party clothes","Torn jeans"],"Dress one level above the workplace."),
 q(B,"Which behaviour is unprofessional?","Gossiping about colleagues",["Asking for help","Taking notes","Saying thank you"],"Gossip damages trust."),
 q(I,"You make a mistake that affects the team. What is the best action?","Tell them quickly, own it and suggest a fix",["Hide it","Blame someone","Hope nobody notices"],"Honesty and a fix build trust."),
 q(I,"Why is it important to keep promises at work?","It builds your reputation as dependable",["It is not important","It wastes time","It is only for managers"],"Reliability opens doors."),
 q(I,"Which is a good use of office computers?","Work tasks and approved learning",["Streaming movies","Installing random software","Sharing others' passwords"],"Respect company rules and security."),
 q(A,"A manager gives vague instructions. What should you do?","Ask clarifying questions and write down your understanding",["Guess","Wait silently","Do nothing"],"Confirming early avoids rework."),
 q(A,"A colleague asks you to share confidential data. What is the right action?","Refuse politely and follow the data policy",["Share it quietly","Post it online","Sell it"],"Confidentiality is a core professional duty."),
 q(A,"What is the best way to say no to extra work you cannot manage?","Explain your current load and suggest alternatives",["Ignore the request","Say yes and fail","Complain about the person"],"Clear and constructive."),
]),
("mindset", "Mindset, Stress & Adaptability", [
 q(B,"What does a growth mindset say?","'I can't do it yet.'",["'I'm just not smart.'","'It's impossible.'","'Why try?'"],"Skills grow with practice."),
 q(B,"What is a good way to handle stress before an exam or interview?","Prepare early and take short breaks",["Stay up all night","Skip meals","Avoid thinking about it"],"Preparation and rest help."),
 q(B,"What should you do after failing a test?","Find out what went wrong and plan to improve",["Give up","Blame the teacher","Hide the result"],"Failure gives information."),
 q(I,"You were rejected after an interview. What is the healthiest response?","Ask for feedback and prepare for the next one",["Decide you are useless","Stop applying","Blame everyone"],"Each interview is practice."),
 q(I,"Why is adaptability valued by employers?","Technology and tasks change quickly",["Rules never change","Work never changes","Employers dislike learning"],"Learning quickly is a major advantage."),
 q(I,"What is a good response to a sudden change in plans?","Stay calm and adjust the plan",["Refuse to change","Panic","Blame others"],"Flexibility is a strength."),
 q(A,"You feel overwhelmed by too much work. What should you do first?","Break the work down, prioritise and ask for help if needed",["Ignore it","Quit","Work all night"],"Make the load visible and manageable."),
 q(A,"Which habit best builds long-term skill?","Regular practice with feedback",["Reading once","Memorising answers","Avoiding hard tasks"],"Deliberate practice."),
 q(A,"What is 'imposter feeling'?","Feeling you do not deserve your success despite evidence",["Being a real imposter","Being lazy","Lying at work"],"It is common; talking to a mentor helps."),
]),
("ethics", "Ethics, Responsibility & Learning", [
 q(B,"What does integrity mean?","Doing the right thing even when no one is watching",["Doing what is easy","Following the crowd","Winning at all costs"],"Honesty builds long-term trust."),
 q(B,"Is it acceptable to copy another student's project and submit it as yours?","No, it is plagiarism",["Yes if they agree","Yes if time is short","Yes if it is online"],"Always credit your sources."),
 q(B,"Why should you keep learning after getting a job?","Skills and tools keep changing",["You must not","Learning is only for students","It is not useful"],"Lifelong learning keeps you employable."),
 q(I,"You find a bug that could harm users. What is the right action?","Report it to the right person immediately",["Hide it","Wait","Fix it silently without telling anyone"],"Transparency prevents harm."),
 q(I,"What is the right way to use online code in a project?","Check the licence and give credit",["Copy without reading","Remove the author's name","Sell it as your own"],"Respect licences."),
 q(I,"Why is accountability important?","You take responsibility for your results and actions",["It blames others","It avoids work","It is optional"],"Teams trust accountable people."),
 q(A,"Your friend asks you to share your assignment code. What is the best response?","Offer to explain the idea, not give the code",["Send the code","Ignore","Sell it"],"Help them learn without copying."),
 q(A,"A client asks for a shortcut that could harm users' data. What do you do?","Explain the risk and propose a safe alternative",["Do it quietly","Refuse without explaining","Hide the risk"],"Professional ethics protect users."),
 q(A,"Why mention your mistakes in a project review?","Shared learning helps the whole team improve",["To get blamed","It is not useful","To lose the job"],"Blameless reviews improve teams."),
]),
]

from bank_soft2 import SC
SECTIONS = SECTIONS + SC["soft"]
