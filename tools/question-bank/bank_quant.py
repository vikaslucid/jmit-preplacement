from qlib import B, I, A, q
LANG = "python"
# Quantitative aptitude for competitive exams: seven sections, six questions each. Every answer is recomputed by build.py.
SECTIONS = [
("number", "Number System & Simplification", [
 q(B,"What is the LCM of 12 and 18?","36",["6","72","54"],"12 = 2^2 x 3 and 18 = 2 x 3^2. The LCM takes the highest powers: 2^2 x 3^2 = 36.",None,False,"__import__('math').lcm(12, 18)"),
 q(B,"What is the HCF of 36 and 48?","12",["6","24","144"],"The common prime factors are 2^2 x 3 = 12.",None,False,"__import__('math').gcd(36, 48)"),
 q(I,"What is the sum of the first 20 natural numbers?","210",["200","190","420"],"n(n + 1) / 2 = 20 x 21 / 2 = 210.",None,False,"sum(range(1, 21))"),
 q(I,"What is the remainder when 2^10 is divided by 7?","2",["1","3","4"],"2^10 = 1024 = 7 x 146 + 2. The powers of 2 repeat their remainders 2, 4, 1 every 3 steps, and 10 leaves 1 over, which gives 2.",None,False,"2 ** 10 % 7"),
 q(A,"How many prime numbers are there from 1 to 30?","10",["9","11","8"],"They are 2, 3, 5, 7, 11, 13, 17, 19, 23 and 29.",None,False,"len([n for n in range(2, 31) if all(n % d for d in range(2, n))])"),
 q(A,"What is the unit digit of 7^123?","3",["7","9","1"],"The unit digits of the powers of 7 repeat 7, 9, 3, 1. Since 123 leaves remainder 3 when divided by 4, the digit is the 3rd one: 3.",None,False,"7 ** 123 % 10"),
]),
("percent", "Percentage, Profit & Loss", [
 q(B,"What is 25% of 480?","120",["96","100","240"],"25% = 1/4, and 480 / 4 = 120.",None,False,"480 * 25 // 100"),
 q(B,"An article is bought for ₹200 and sold for ₹250. What is the profit percentage?","25",["20","50","30"],"Profit = 50 and profit % = 50 / 200 x 100 = 25%.",None,False,"(250 - 200) * 100 // 200"),
 q(I,"A price rises by 10% and then falls by 10%. What is the net percentage change (a negative number means a decrease)?","-1",["0","1","-10"],"1.10 x 0.90 = 0.99, so the price is 1% lower than at the start.",None,False,"round((1.1 * 0.9 - 1) * 100)"),
 q(I,"The marked price is ₹500 and the shopkeeper gives a 20% discount. The article cost ₹320. What is the profit percentage?","25",["20","30","40"],"Selling price = 500 x 0.8 = ₹400. Profit = 80, and 80 / 320 x 100 = 25%.",None,False,"(500 * 80 // 100 - 320) * 100 // 320"),
 q(A,"Two successive discounts of 10% and 20% equal a single discount of what percentage?","28",["30","25","27"],"After both discounts the price is 0.9 x 0.8 = 0.72 of the original, so the discount is 28%.",None,False,"100 - int(100 * 0.9 * 0.8)"),
 q(A,"A town's population of 10,000 grows 10% every year. What is the population after 2 years?","12100",["12000","12200","11000"],"10,000 x 1.1 x 1.1 = 12,100.",None,False,"10000 * 110 * 110 // 10000"),
]),
("ratio", "Ratio, Proportion & Partnership", [
 q(B,"₹120 is divided in the ratio 2 : 3. What is the larger share?","72",["48","60","80"],"The total is 5 parts, one part is 24, and the larger share is 3 x 24 = 72.",None,False,"120 * 3 // 5"),
 q(B,"If a : b = 2 : 3 and b : c = 4 : 5, what is a : b : c?","8 : 12 : 15",["2 : 3 : 5","8 : 12 : 5","6 : 9 : 15"],"Make b equal in both ratios: a : b = 8 : 12 and b : c = 12 : 15, so a : b : c = 8 : 12 : 15."),
 q(I,"A and B invest ₹6,000 and ₹9,000 for the same time. The profit is ₹5,000. What is B's share?","3000",["2000","2500","3500"],"The investments are in the ratio 2 : 3, so B gets 3/5 of ₹5,000 = ₹3,000.",None,False,"5000 * 9000 // 15000"),
 q(I,"What is the fourth proportional to 3, 6 and 9?","18",["12","15","27"],"3 : 6 = 9 : x, so x = 6 x 9 / 3 = 18.",None,False,"6 * 9 // 3"),
 q(A,"A invests ₹4,000 for 12 months and B invests ₹6,000 for 8 months. The profit is ₹9,600. What is A's share?","4800",["4000","5200","6000"],"Capital x time: A = 48,000 and B = 48,000, which is a 1 : 1 ratio, so A gets half.",None,False,"9600 * (4000 * 12) // (4000 * 12 + 6000 * 8)"),
 q(A,"The ages of two people are in the ratio 3 : 5 and their total is 40 years. What is the age of the younger person?","15",["12","18","24"],"The total is 8 parts, one part is 5 years, and the younger person is 3 x 5 = 15.",None,False,"40 * 3 // 8"),
]),
("work", "Time, Work, Speed & Mixtures", [
 q(B,"A can finish a job in 10 days and B in 15 days. In how many days can they finish it together?","6",["5","12","25"],"Together they do 1/10 + 1/15 = 1/6 of the job per day, so they need 6 days.",None,False,"10 * 15 // (10 + 15)"),
 q(B,"A car runs at 60 km/h for 3.5 hours. How far does it travel (in km)?","210",["180","200","240"],"Distance = speed x time = 60 x 3.5 = 210 km.",None,False,"60 * 7 // 2"),
 q(I,"A 150 m long train runs at 54 km/h. How many seconds does it take to cross a pole?","10",["9","15","27"],"54 km/h = 54 x 5/18 = 15 m/s. Time = 150 / 15 = 10 seconds.",None,False,"150 * 18 // (54 * 5)"),
 q(I,"A boat goes 15 km/h in still water and the stream flows at 5 km/h. How many hours does it need to go 40 km downstream?","2",["2.5","4","3"],"The downstream speed is 15 + 5 = 20 km/h, and 40 / 20 = 2 hours.",None,False,"40 // (15 + 5)"),
 q(A,"30 kg of rice at ₹40/kg is mixed with 20 kg of rice at ₹60/kg. What is the cost per kg of the mixture (in ₹)?","48",["50","52","45"],"Total cost = 1200 + 1200 = ₹2,400 for 50 kg, so ₹48/kg.",None,False,"(30 * 40 + 20 * 60) // 50"),
 q(A,"A father is 3 times as old as his son. After 10 years he will be twice as old. How old is the son now?","10",["8","12","15"],"Let the son be x years: 3x + 10 = 2(x + 10), which gives x = 10 (father 30)."),
]),
("interest", "Simple & Compound Interest", [
 q(B,"What is the simple interest on ₹5,000 at 8% per year for 3 years (in ₹)?","1200",["1000","1400","1500"],"SI = P x R x T / 100 = 5000 x 8 x 3 / 100 = ₹1,200.",None,False,"5000 * 8 * 3 // 100"),
 q(B,"What is the amount if ₹1,000 earns simple interest at 10% per year for 2 years (in ₹)?","1200",["1100","1020","1210"],"Interest = ₹200, so the amount is 1000 + 200 = ₹1,200.",None,False,"1000 + 1000 * 10 * 2 // 100"),
 q(I,"What is the compound interest on ₹10,000 at 10% per year for 2 years (in ₹)?","2100",["2000","2200","1100"],"Amount = 10,000 x 1.1 x 1.1 = 12,100, so the interest is ₹2,100.",None,False,"10000 * 121 // 100 - 10000"),
 q(I,"What is the difference between compound and simple interest on ₹5,000 at 10% for 2 years (in ₹)?","50",["100","25","500"],"CI = 1,050 and SI = 1,000, so the difference is ₹50. The shortcut is P x (R/100)^2 = 5000 x 0.01 = 50.",None,False,"(5000 * 121 // 100 - 5000) - 5000 * 10 * 2 // 100"),
 q(A,"A sum doubles in 5 years at simple interest. What is the rate of interest per year (in %)?","20",["10","15","25"],"The interest equals the principal in 5 years, so the rate is 100 / 5 = 20% a year.",None,False,"100 // 5"),
 q(A,"At 10% simple interest per year, in how many years does a sum become three times itself?","20",["10","15","30"],"It must earn 200% of the principal. 200 / 10 = 20 years.",None,False,"200 // 10"),
]),
("pnc", "Permutation, Combination & Probability", [
 q(B,"In how many ways can the letters of the word CAT be arranged?","6",["3","9","12"],"3 different letters give 3! = 6 arrangements.",None,False,"__import__('math').factorial(3)"),
 q(B,"What is the probability of getting an even number when a fair die is rolled?","1/2",["1/3","1/6","2/3"],"The even faces are 2, 4 and 6, which is 3 out of 6.",None,False,"F(3, 6)"),
 q(I,"In how many ways can the letters of the word LEVEL be arranged?","30",["60","120","15"],"5 letters with L repeated twice and E repeated twice: 5! / (2! x 2!) = 120 / 4 = 30.",None,False,"120 // 4"),
 q(I,"Two fair dice are rolled. What is the probability that the sum is 7?","1/6",["1/12","1/9","7/36"],"There are 6 ways to make 7 (1+6, 2+5, 3+4 and the reverses) out of 36.",None,False,"F(6, 36)"),
 q(A,"In how many ways can 2 men and 2 women be chosen from 5 men and 4 women?","60",["20","90","120"],"C(5, 2) x C(4, 2) = 10 x 6 = 60.",None,False,"__import__('math').comb(5, 2) * __import__('math').comb(4, 2)"),
 q(A,"One card is drawn from a standard deck of 52. What is the probability that it is a king or a heart?","4/13",["17/52","1/4","3/13"],"There are 13 hearts and 3 more kings (the king of hearts is already counted): 16 / 52 = 4/13.",None,False,"F(16, 52)"),
]),
("di", "Averages, Data Interpretation & Mensuration", [
 q(B,"What is the average of 10, 20, 30, 40 and 50?","30",["25","35","150"],"The sum is 150 and 150 / 5 = 30.",None,False,"sum([10, 20, 30, 40, 50]) // 5"),
 q(B,"What is the area of a rectangle that is 12 m long and 8 m wide (in square metres)?","96",["40","48","20"],"Area = length x width = 12 x 8 = 96.",None,False,"12 * 8"),
 q(I,"Sales in a table are 120 in January, 150 in February and 180 in March. What is the percentage increase from January to March?","50",["30","60","25"],"The increase is 60, and 60 / 120 x 100 = 50%.",None,False,"(180 - 120) * 100 // 120"),
 q(I,"What is the area of a circle of radius 7 cm? (Use pi = 22/7.)","154",["44","308","49"],"Area = (22/7) x 7 x 7 = 154 square cm.",None,False,"22 * 7 * 7 // 7"),
 q(A,"The average of 5 numbers is 20. When one number is removed, the average of the remaining 4 is 18. What is the number that was removed?","28",["22","30","38"],"The total of the 5 numbers is 100 and the total of the other 4 is 72, so the removed number is 100 - 72 = 28.",None,False,"5 * 20 - 4 * 18"),
 q(A,"What is the total surface area of a cuboid that is 5 cm long, 4 cm wide and 3 cm high (in square cm)?","94",["60","47","120"],"2(lw + wh + lh) = 2(20 + 12 + 15) = 94.",None,False,"2 * (5 * 4 + 4 * 3 + 5 * 3)"),
]),
]
