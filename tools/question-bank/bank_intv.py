from qlib import B, I, A, q
SECTIONS = [
("intro", "Self-Introduction & Common Questions", [
 q(B,"How long should a self-introduction usually be?","About 60 to 90 seconds",["10 seconds","10 minutes","As long as possible"],"Short and focused."),
 q(B,"What should a self-introduction include?","Your name, education, relevant skills or projects and why the role",["Your full life history","Your salary demand","Only hobbies"],"Present, relevant background, goal."),
 q(B,"When the interviewer says 'Tell me about yourself', what do they want?","A short professional summary",["Family history","Your complaints","Your religion"],"Keep it career-related."),
 q(I,"Which is a good answer to 'Why do you want this job?'","Link the role to your skills and interests with a concrete reason",["'I need money.'","'I have no other options.'","'My friend applied.'"],"Show you researched the company."),
 q(I,"What is a good way to talk about your project in an interview?","Explain the problem, what you built, your role and the result",["Only list the technologies","Say it was easy","Say a friend did it"],"Show impact and ownership."),
 q(I,"The interviewer asks 'Where do you see yourself in 5 years?' What is best?","A realistic goal that shows growth in this field",["'In your chair.'","'I don't know.'","'Somewhere else'"],"Show ambition with realism."),
 q(A,"You have little experience. What should you emphasise?","Projects, learning speed and eagerness with examples",["Apologise for it","Pretend you have experience","Avoid the question"],"Evidence of learning matters."),
 q(A,"How do you answer 'Why should we hire a fresher?'","Highlight fresh skills, learning ability and enthusiasm with an example",["'You have no choice.'","'I will work for free.'","'I am the best.'"],"Back claims with a short example."),
 q(A,"What should you avoid in a self-introduction?","Memorised scripts that sound robotic",["Eye contact","A smile","Examples"],"Be natural; practise key points, not exact words."),
]),
("star", "STAR Answers & Behavioural Questions", [
 q(B,"What does STAR stand for?","Situation, Task, Action, Result",["Skill, Talent, Attitude, Reward","Start, Think, Act, Review","Story, Topic, Answer, Recap"],"A structure for behavioural answers."),
 q(B,"Which part of a STAR answer should be longest?","Action and Result",["Situation only","Task only","The introduction"],"Show what you did and what happened."),
 q(B,"What is a behavioural question?","A question asking about past behaviour, like 'Tell me about a time...'",["A math puzzle","A coding task","A question about the weather"],"Past behaviour predicts future behaviour."),
 q(I,"In a STAR answer about a team project, what should 'Action' describe?","What you personally did",["What the team did in general","What you wish you did","What the teacher did"],"Use 'I' for your actions."),
 q(I,"What should the 'Result' include?","Outcome, ideally with numbers or lessons",["An apology","Nothing","A new story"],"'We cut load time by 30%.'"),
 q(I,"You have no work experience. Where can your STAR stories come from?","College projects, clubs, volunteering and internships",["Nowhere","Only jobs","Movies"],"Any real experience counts."),
 q(A,"The interviewer asks about a failure. What is the best approach?","Describe it honestly, what you learned and what you changed",["Say you never fail","Blame others","Refuse to answer"],"Show learning and growth."),
 q(A,"Which STAR answer is the strongest?","'Our demo failed. I traced the bug, fixed it in an hour and added tests, so the demo ran fine.'",["'Our demo failed. It was bad.'","'We had a project. It was fine.'","'The team handled it.'"],"Specific action and result."),
 q(A,"How many stories should you prepare before interviews?","Several flexible ones that cover teamwork, challenge, failure and leadership",["One only","None","Fifty memorised ones"],"Reusable stories adapt to many questions."),
]),
("technical", "Technical & HR Round Preparation", [
 q(B,"What should you do before an interview?","Research the company and the role",["Nothing","Memorise the CEO's address","Look at social media only"],"Preparation shows interest."),
 q(B,"What should you bring to an in-person interview?","Copies of your resume and a notebook",["A friend","Food","Nothing"],"Be organised."),
 q(B,"What if you do not know a technical answer?","Say so honestly and explain how you would find out or what you do know",["Make one up","Stay silent","Change the topic"],"Honesty plus reasoning is respected."),
 q(I,"When solving a coding question in an interview, what helps most?","Think aloud and clarify the problem first",["Silently write code","Write code immediately","Ask the interviewer to solve it"],"They assess your thinking."),
 q(I,"Which resume project description is best?","'Built a quiz app with Spring Boot and React used by 60 students.'",["'A project.'","'Used many technologies.'","'Made something cool.'"],"Name the result and technologies."),
 q(I,"An HR round question: 'What is your expected salary?' Best approach?","Say you are open to the company's range based on the role and your skills",["Quote a huge number","Say you do not care","Refuse to answer"],"Research the market range."),
 q(A,"The interviewer challenges your answer. What is the best reaction?","Stay calm, listen and defend or adjust politely with reasoning",["Argue angrily","Give up instantly","Ignore them"],"They may be testing composure."),
 q(A,"A coding task seems impossible. What should you do?","Explain your approach, start with a simple solution and improve it",["Say you cannot","Give no answer","Leave the interview"],"Partial progress with clear thinking scores."),
 q(A,"Why mention the exact technologies and your role in a project?","So the interviewer can judge your real contribution",["To use big words","To fill time","To avoid questions"],"Be ready for follow-up questions on each item."),
]),
("closing", "Closing, Questions & Follow-up", [
 q(B,"What should you do at the end when asked 'Do you have any questions?'","Ask two or three thoughtful questions",["Say 'No' immediately","Ask about holidays only","Ask the salary only"],"It shows interest."),
 q(B,"Which is a good question to ask the interviewer?","'What does success look like in the first six months?'",["'When can I leave early?'","'Do you pay well?' only","'What does your company do?'"],"Shows motivation and research."),
 q(B,"What should you do after an interview?","Send a short thank-you email",["Nothing","Call every hour","Post about it publicly"],"Courtesy leaves a good impression."),
 q(I,"What is a good way to describe a weakness?","Name a real one and show how you are improving it",["Say you have none","Say 'I work too hard'","Name a serious flaw with no plan"],"Honest, with an improvement plan."),
 q(I,"What should you do if you have not heard back after the stated time?","Politely follow up once by email",["Call repeatedly","Do nothing forever","Complain online"],"Be patient and professional."),
 q(I,"If you get two offers, what is the professional approach?","Compare calmly, then inform both companies honestly and on time",["Accept both","Ignore one","Lie to both"],"Honesty protects your reputation."),
 q(A,"You were rejected. What should you do?","Thank them and ask for feedback",["Argue","Ignore them","Complain publicly"],"Feedback is valuable."),
 q(A,"Which question should you avoid asking first in an interview?","'How many holidays do I get?'",["'What does the team work on?'","'How is performance measured?'","'What learning support is there?'"],"Focus on the work first, benefits later."),
 q(A,"You are asked an illegal or inappropriate personal question. What is the best response?","Politely steer back to your skills for the role",["Answer angrily","Walk out","Lie"],"Stay professional."),
]),
]

from bank_soft2 import SC
SECTIONS = SECTIONS + SC["intv"]
