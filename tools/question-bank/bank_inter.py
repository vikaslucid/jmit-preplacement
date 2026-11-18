from qlib import B, I, A, q
SECTIONS = [
("team", "Teamwork", [
 q(B,"What is the main benefit of teamwork?","Combining different skills to achieve more",["Doing less work yourself always","Avoiding all conflict","Being the only decision-maker"],"Teams share skills and ideas."),
 q(B,"A good team member is:","Reliable and respectful of others' ideas",["Always the loudest","Silent in all meetings","Late but talented"],"Reliability builds trust."),
 q(B,"What should you do if you finish your task early?","Offer to help a teammate",["Wait silently","Leave without telling anyone","Start another project secretly"],"Helping lifts the whole team."),
 q(I,"A teammate is not doing their part of a group project. What is the best first step?","Talk to them privately and ask if they need help",["Complain to everyone","Do their part silently forever","Remove their name"],"Start with a private, friendly conversation."),
 q(I,"Your idea is not chosen by the group. What should you do?","Accept the decision and support it",["Refuse to work","Keep arguing","Complain after the meeting"],"Commit to the team decision."),
 q(I,"How should credit for a successful project be shared?","Acknowledge everyone who contributed",["Take it yourself","Give it only to the leader","Give none"],"Recognition builds morale."),
 q(A,"Two members both want to lead. What is the best resolution?","Discuss strengths and agree roles based on the project needs",["Draw lots and ignore skills","Let the louder one win","Cancel the project"],"Roles should fit the work."),
 q(A,"A quiet teammate rarely speaks in meetings. How can you include them?","Ask for their view directly and give them time",["Ignore them","Interrupt them","Assume they have no ideas"],"Inclusion improves decisions."),
 q(A,"What is 'social loafing' in a team?","Some members put in less effort because others will do it",["Meeting in a social place","Over-working","Sharing credit equally"],"Clear roles and checkpoints reduce it."),
]),
("feedback", "Giving & Taking Feedback", [
 q(B,"How should you receive feedback?","Listen fully, then decide what to apply",["Defend yourself at once","Ignore it","Argue about every point"],"Listening first keeps the conversation useful."),
 q(B,"Good feedback should be:","Specific and about the work",["About the person's character","Vague","Public to embarrass"],"'Your report had no summary' beats 'you are careless'."),
 q(B,"Why ask for examples when receiving feedback?","It helps you understand exactly what to change",["To prove the person wrong","To end the talk","To look clever"],"Examples make advice usable."),
 q(I,"Your senior says your code needs better naming. How do you respond?","Thank them, ask for examples and fix it",["Say naming is not important","Ask them to do it","Stay silent and change nothing"],"Treat feedback as free learning."),
 q(I,"You must give a peer critical feedback. What is the best approach?","Do it privately, mention the specific issue and suggest an improvement",["Post it in the group chat","Hint through jokes","Wait for months"],"Private, specific and constructive."),
 q(I,"What is a 'feedback sandwich'?","Positive point, area to improve, positive point",["Three negative points","Only compliments","A written test"],"It softens the message; keep it honest."),
 q(A,"You receive harsh, unfair feedback. What is the best response?","Stay calm, ask for specifics and look for the useful part",["Reply angrily","Ignore the person","Complain to others first"],"Stay professional and extract what helps."),
 q(A,"Why is feedback timing important?","Soon after the event, it is more relevant and easier to act on",["It is useless after an hour","Only annual reviews count","Delay makes it stronger"],"Fresh feedback is clearer."),
 q(A,"What does a growth mindset do with criticism?","Treats it as information to improve",["Takes it as an attack","Hides from it","Ignores all of it"],"Mistakes are chances to learn."),
]),
("conflict", "Handling Conflict & Disagreement", [
 q(B,"What is the best first step in a disagreement?","Listen to the other person's view",["Raise your voice","Walk away silently","Gossip about them"],"Understanding comes before solving."),
 q(B,"Where should you raise a problem with a colleague?","In private",["In front of everyone","On social media","In the group chat"],"Public criticism creates defensiveness."),
 q(B,"Conflicts at work are best solved by focusing on:","The problem, not the person",["Who is to blame","Who is senior","Who is louder"],"Attack the problem, not the person."),
 q(I,"Two teammates give opposite solutions. How can the team decide?","Compare both against the shared goal",["Vote on who is friendlier","Choose the senior's idea always","Let the louder win"],"Goal-based decisions are fairer."),
 q(I,"A classmate takes credit for your work. What is the best action?","Speak to them calmly and clarify, and tell the teacher if needed",["Take revenge","Say nothing forever","Post about it publicly"],"Be direct first, escalate if needed."),
 q(I,"What does empathy mean?","Understanding how someone feels",["Agreeing with everything","Pitying people","Giving gifts"],"You can understand without agreeing."),
 q(A,"You disagree with your manager's plan. What is the best way to speak up?","Share concerns respectfully with data, then follow the final decision",["Say nothing and complain later","Do the opposite quietly","Argue in front of the team"],"Disagree and commit."),
 q(A,"A heated argument is escalating. What is the wisest step?","Pause and continue when everyone is calmer",["Shout louder","Leave the project","Insult back"],"Strong emotions block thinking."),
 q(A,"Which phrase reduces defensiveness?","'I felt confused when the deadline changed.'",["'You always change the deadline.'","'You are lazy.'","'That was stupid.'"],"I-statements describe your experience."),
]),
("culture", "Working with Different People", [
 q(B,"Why is respecting differences important at work?","Diverse views lead to better solutions",["It is only a rule","It wastes time","It slows decisions always"],"Different backgrounds bring new ideas."),
 q(B,"How should you address a senior colleague you do not know well?","Politely, by name and title where appropriate",["By a nickname","By shouting","By ignoring"],"Start formal; follow their lead."),
 q(B,"What is good manners in a meeting?","Arriving on time and not interrupting",["Talking over others","Using your phone","Arriving late"],"Respect others' time."),
 q(I,"A colleague speaks English with an accent. What is the right attitude?","Focus on the message and be patient",["Correct them publicly","Laugh","Avoid them"],"Respect and patience."),
 q(I,"A new person joins your team. What helps?","Introduce them and explain how the team works",["Leave them to figure it out","Ignore them","Give only the hardest work"],"Small welcomes help people settle."),
 q(I,"Which statement shows professionalism with a customer?","'Thank you for waiting. I will fix this today.'",["'It is not my job.'","'Why are you complaining?'","'Wait outside.'"],"Calm, helpful and clear."),
 q(A,"You hear a joke that offends a colleague. What is the best action?","Stay respectful, do not join in, and speak up politely if needed",["Laugh along","Spread it","Ignore the colleague's feelings"],"Respectful workplaces need small acts."),
 q(A,"Your team works across time zones. What is most important?","Clear written updates and agreed meeting times",["Calling at midnight","No updates","Assuming everyone is online"],"Plan communication for everyone."),
 q(A,"What builds trust fastest in a new team?","Doing what you promised, on time",["Making large promises","Avoiding all work","Talking about others"],"Consistency beats words."),
]),
]

from bank_soft2 import SC
SECTIONS = SECTIONS + SC["inter"]
