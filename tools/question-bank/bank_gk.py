from qlib import B, I, A, q
LANG = "python"
# General awareness for government exams. Only stable, long-settled facts: no current affairs, which go out of date.
# These are concept questions: a teacher should review them. Six sections, six questions each.
SECTIONS = [
("polity", "Indian Polity", [
 q(B,"Who is the constitutional head of the Indian state?","The President",["The Prime Minister","The Chief Justice","The Speaker of the Lok Sabha"],"The President is the head of state. The Prime Minister heads the government."),
 q(B,"On which date did the Constitution of India come into effect?","26 January 1950",["15 August 1947","26 November 1949","2 October 1950"],"It was adopted on 26 November 1949 and came into force on 26 January 1950, which we celebrate as Republic Day."),
 q(I,"In which part of the Constitution are the Fundamental Rights given?","Part III",["Part I","Part IV","Part V"],"Part III contains the Fundamental Rights. Part IV contains the Directive Principles."),
 q(I,"What is the minimum age to be elected as a member of the Lok Sabha?","25 years",["18 years","21 years","30 years"],"A Lok Sabha member must be at least 25. A Rajya Sabha member must be at least 30."),
 q(A,"Who presides over a joint sitting of the two Houses of Parliament?","The Speaker of the Lok Sabha",["The President","The Vice-President","The Prime Minister"],"Article 108 gives this role to the Speaker."),
 q(A,"Which Article allows the President to declare a National Emergency?","Article 352",["Article 356","Article 370","Article 21"],"Article 352 deals with National Emergency. Article 356 deals with President's rule in a state."),
]),
("history", "Indian History", [
 q(B,"Who is known as the Father of the Nation in India?","Mahatma Gandhi",["Jawaharlal Nehru","Sardar Patel","B. R. Ambedkar"],"Mahatma Gandhi led the non-violent freedom movement."),
 q(B,"In which year did India become independent?","1947",["1942","1950","1935"],"India became independent on 15 August 1947."),
 q(I,"In which year did the Jallianwala Bagh massacre take place?","1919",["1905","1930","1942"],"It took place in Amritsar on 13 April 1919."),
 q(I,"Who founded the Mughal Empire in India?","Babur",["Akbar","Humayun","Shah Jahan"],"Babur won the first Battle of Panipat in 1526 and founded the empire."),
 q(A,"In which year was the Battle of Plassey fought?","1757",["1526","1857","1764"],"The British East India Company under Robert Clive defeated the Nawab of Bengal in 1757."),
 q(A,"Who was the first Governor-General of independent India (the Dominion of India)?","Lord Mountbatten",["C. Rajagopalachari","Lord Curzon","Lord Dalhousie"],"Lord Mountbatten held the post from 1947. C. Rajagopalachari was the first Indian to hold it."),
]),
("geography", "Indian Geography", [
 q(B,"Which is the largest state of India by area?","Rajasthan",["Madhya Pradesh","Maharashtra","Uttar Pradesh"],"Rajasthan is the largest Indian state by area."),
 q(B,"Which is the longest river of India?","Ganga",["Yamuna","Godavari","Narmada"],"The Ganga, about 2,500 km long, is the longest river flowing through India."),
 q(I,"Which is the highest peak in India?","Kanchenjunga",["Mount Everest","K2","Nanda Devi"],"Kanchenjunga (8,586 m) is the highest peak entirely within India. Everest is in Nepal and Tibet."),
 q(I,"Through how many Indian states does the Tropic of Cancer pass?","8",["5","6","10"],"Gujarat, Rajasthan, Madhya Pradesh, Chhattisgarh, Jharkhand, West Bengal, Tripura and Mizoram."),
 q(A,"Which is the largest hot desert in India?","The Thar Desert",["The Gobi Desert","The Sahara","The Deccan Plateau"],"The Thar Desert lies mainly in Rajasthan."),
 q(A,"Chilika, the largest coastal lagoon in India, is in which state?","Odisha",["Kerala","Andhra Pradesh","Tamil Nadu"],"Chilika Lake is on the coast of Odisha."),
]),
("science", "General Science", [
 q(B,"What is the chemical symbol of gold?","Au",["Ag","Go","Gd"],"Au comes from the Latin word 'aurum'. Ag is silver."),
 q(B,"Which gas do plants take in during photosynthesis?","Carbon dioxide",["Oxygen","Nitrogen","Hydrogen"],"Plants use carbon dioxide, water and sunlight to make food and release oxygen."),
 q(I,"The lack of which vitamin causes scurvy?","Vitamin C",["Vitamin A","Vitamin D","Vitamin K"],"Vitamin C is found in citrus fruits and amla."),
 q(I,"What is the SI unit of force?","Newton",["Joule","Pascal","Watt"],"One newton is the force that gives a 1 kg mass an acceleration of 1 m/s^2."),
 q(A,"Which is the hardest natural substance?","Diamond",["Graphite","Quartz","Iron"],"Diamond is a form of carbon in which every atom is strongly bonded to four others."),
 q(A,"What is the normal human body temperature in degrees Celsius?","About 37",["About 30","About 42","About 25"],"37 °C is 98.6 °F."),
]),
("economy", "Indian Economy Basics", [
 q(B,"What is the full form of GDP?","Gross Domestic Product",["General Domestic Profit","Gross Daily Production","Global Development Plan"],"GDP is the total value of goods and services produced in a country in a period."),
 q(B,"Which body was replaced by NITI Aayog in 2015?","The Planning Commission",["The Finance Commission","The Election Commission","The Reserve Bank of India"],"NITI Aayog replaced the Planning Commission on 1 January 2015."),
 q(I,"In which year was the Goods and Services Tax (GST) introduced in India?","2017",["2014","2015","2019"],"GST came into effect on 1 July 2017."),
 q(I,"Agriculture belongs to which sector of the economy?","Primary sector",["Secondary sector","Tertiary sector","Quaternary sector"],"The primary sector uses natural resources: farming, fishing, mining."),
 q(A,"What does 'inflation' mean?","A sustained rise in the general price level",["A fall in prices","A rise in the value of the rupee","An increase in bank deposits"],"With inflation, the same money buys fewer goods and services."),
 q(A,"What does 'fiscal deficit' measure?","The government's total spending minus its total income, excluding borrowing",["The difference between exports and imports","The profit of public sector companies","The tax collected in a year"],"It shows how much the government must borrow to meet its spending."),
]),
("computer", "Computer Awareness", [
 q(B,"What is the full form of CPU?","Central Processing Unit",["Central Program Unit","Computer Personal Unit","Control Processing Utility"],"The CPU is the brain of the computer."),
 q(B,"Which of these is an input device?","Keyboard",["Monitor","Printer","Speaker"],"Input devices send data into the computer. Monitors, printers and speakers are output devices."),
 q(I,"How many bits make 1 byte?","8",["4","16","10"],"1 byte = 8 bits."),
 q(I,"Which keyboard shortcut copies the selected text in most programs?","Ctrl + C",["Ctrl + V","Ctrl + X","Ctrl + Z"],"Ctrl + V pastes, Ctrl + X cuts and Ctrl + Z undoes."),
 q(A,"Which of these is an operating system?","Linux",["MySQL","Google Chrome","Python"],"MySQL is a database, Chrome is a browser and Python is a programming language."),
 q(A,"What is the full form of URL?","Uniform Resource Locator",["Universal Reference Link","Unified Route Locator","Uniform Remote Location"],"A URL is the address of a page or file on the internet."),
]),
]
