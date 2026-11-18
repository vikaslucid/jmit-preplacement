from qlib import B, I, A, q
LANG = "python"
# Banking and financial awareness for bank exams. Concepts and long-settled facts only: no current rates or figures.
# Concept questions: a teacher should review them. Six sections, six questions each.
SECTIONS = [
("basics", "Banking Basics", [
 q(B,"Which is the central bank of India?","The Reserve Bank of India (RBI)",["The State Bank of India","NABARD","SEBI"],"The RBI regulates banks, issues currency and manages monetary policy."),
 q(B,"A savings account is mainly meant for...","Individuals to save money and earn interest",["Companies to run daily business","Borrowing large loans","Trading shares"],"Savings accounts allow deposits and withdrawals and pay interest on the balance."),
 q(I,"Where is the headquarters of the Reserve Bank of India?","Mumbai",["New Delhi","Kolkata","Chennai"],"The RBI's central office is in Mumbai."),
 q(I,"Which authority issues Indian banknotes of ₹2 and above?","The Reserve Bank of India",["The Ministry of Finance","SEBI","The State Bank of India"],"Coins and the ₹1 note are issued by the Government of India. Other notes are issued by the RBI."),
 q(A,"Commercial banks in India are regulated under which law?","The Banking Regulation Act, 1949",["The Companies Act, 1956","The Income Tax Act, 1961","The Consumer Protection Act"],"The Banking Regulation Act gives the RBI the power to license and supervise banks."),
 q(A,"Which institution acts as the banker to the Government of India?","The Reserve Bank of India",["The State Bank of India only","NABARD","The Finance Ministry"],"The RBI keeps the government's accounts and manages its public debt."),
]),
("payments", "Payments & Digital Banking", [
 q(B,"What is the full form of UPI?","Unified Payments Interface",["Universal Payment Institution","United Pay Index","Unique Personal Identifier"],"UPI lets you send money instantly from your bank account using a mobile app."),
 q(B,"What is the full form of ATM?","Automated Teller Machine",["Automatic Transfer Method","Authorised Transaction Machine","Account Transfer Module"],"An ATM lets customers withdraw cash and do simple banking without a cashier."),
 q(I,"Which system is used to settle high-value payments individually in real time?","RTGS",["NEFT","Cheque clearing","ECS"],"RTGS stands for Real Time Gross Settlement. Each transfer is settled one by one, immediately."),
 q(I,"NEFT settles payments...","In batches",["Only in cash","Only for amounts above a very large limit","Only on bank holidays"],"NEFT is National Electronic Funds Transfer. It settles in batches, unlike the one-by-one settlement of RTGS."),
 q(A,"What is the full form of IMPS?","Immediate Payment Service",["Instant Money Payment System","Internet Money Processing Scheme","Interbank Mobile Payment Standard"],"IMPS gives instant interbank transfers through mobile, internet and ATM."),
 q(A,"What is 'phishing'?","A fraud that tricks people into revealing their banking details",["A way to save tax","A type of loan","A bank's savings scheme"],"Never share your OTP, PIN or password. A bank never asks for them."),
]),
("policy", "Monetary Policy Terms", [
 q(B,"What is the repo rate?","The rate at which the RBI lends short-term money to commercial banks",["The rate banks charge for home loans","The rate at which banks borrow from each other","The tax rate on bank deposits"],"Repo means 'repurchase'. Banks sell securities to the RBI and agree to buy them back."),
 q(B,"What does inflation mean?","A rise in the general level of prices",["A fall in prices","An increase in tax","A rise in bank deposits"],"As prices rise, each rupee buys less."),
 q(I,"What is the Cash Reserve Ratio (CRR)?","The share of a bank's deposits that it must keep with the RBI as cash",["The share of loans that must be repaid","The rate charged on cash loans","The ratio of cash to gold in a bank"],"CRR money earns no interest and cannot be lent out."),
 q(I,"What is the Statutory Liquidity Ratio (SLR)?","The share of deposits that banks must hold in liquid assets such as cash, gold and government securities",["The rate at which the RBI lends","The ratio of profit to deposits","The interest paid on savings"],"Unlike CRR, SLR is kept with the bank itself, in approved liquid assets."),
 q(A,"What is the reverse repo rate?","The rate at which the RBI borrows money from banks",["The rate at which banks lend to the public","The rate on gold loans","The rate on fixed deposits"],"It is the opposite of the repo rate: here the RBI takes money from the banking system."),
 q(A,"Which committee decides the repo rate in India?","The Monetary Policy Committee (MPC)",["The Finance Commission","The Planning Commission","The Competition Commission"],"The six-member MPC meets regularly to set the policy rate."),
]),
("loans", "Loans & Credit", [
 q(B,"What is the full form of EMI?","Equated Monthly Instalment",["Easy Monthly Interest","Extra Money Instalment","Equal Money Index"],"An EMI is a fixed monthly payment that covers both interest and part of the principal."),
 q(B,"A loan taken to buy a house is called a...","Home loan (housing loan)",["Gold loan","Overdraft","Crop loan"],"The house usually serves as security for the loan."),
 q(I,"When does a loan become a Non-Performing Asset (NPA)?","When interest or principal stays unpaid for more than 90 days",["When the borrower pays early","When the bank closes","When the interest rate is high"],"The 90-day rule is the standard test for classifying a loan as an NPA."),
 q(I,"What does a credit score such as the CIBIL score show?","How reliably a person has repaid loans in the past",["How much money a person has in the bank","A person's age","A person's tax slab"],"A higher score makes it easier to get a loan at a better rate."),
 q(A,"What is collateral?","An asset pledged as security for a loan",["A kind of interest rate","A bank's profit","A tax on loans"],"If the borrower fails to repay, the lender can sell the collateral."),
 q(A,"Which of these is part of priority sector lending in India?","Agriculture",["Luxury cars","Foreign holidays","Share trading"],"Priority sectors include agriculture, MSMEs, education, housing and weaker sections."),
]),
("insure", "Insurance & Financial Markets", [
 q(B,"Which body regulates the insurance sector in India?","IRDAI",["SEBI","RBI","NABARD"],"IRDAI is the Insurance Regulatory and Development Authority of India."),
 q(B,"Which body regulates the securities (stock) market in India?","SEBI",["IRDAI","RBI","NITI Aayog"],"SEBI is the Securities and Exchange Board of India."),
 q(I,"The Sensex is the stock market index of which exchange?","The Bombay Stock Exchange (BSE)",["The National Stock Exchange (NSE)","The London Stock Exchange","The MCX"],"The Sensex tracks 30 large companies listed on the BSE."),
 q(I,"The Nifty 50 is the stock market index of which exchange?","The National Stock Exchange (NSE)",["The Bombay Stock Exchange (BSE)","The NASDAQ","The Metropolitan Stock Exchange"],"The Nifty 50 tracks 50 large companies listed on the NSE."),
 q(A,"What is a mutual fund?","A pool of money from many investors, invested in securities by a professional manager",["A loan from a bank","A government tax","A type of savings account with a fixed rate"],"Investors hold units of the fund and share its gains and losses."),
 q(A,"Which of these is a money market instrument?","Treasury bill",["Equity share","Real estate","Gold coin"],"Treasury bills are short-term government securities. The money market deals in short-term funds."),
]),
("inclusion", "Financial Inclusion & Basics", [
 q(B,"What is the aim of the Pradhan Mantri Jan Dhan Yojana (PMJDY)?","To give every household access to a basic bank account",["To give free houses","To cut income tax","To sell insurance only"],"Jan Dhan accounts were started in 2014 as basic accounts with no minimum balance."),
 q(B,"What is Aadhaar?","A 12-digit unique identity number",["A bank account number","A type of loan","A tax slab"],"Aadhaar is issued by UIDAI and can be used for identity checks, including bank KYC."),
 q(I,"What does KYC stand for?","Know Your Customer",["Keep Your Cash","Key Yield Certificate","Know Your Credit"],"Banks verify identity and address before opening an account, to prevent fraud and money laundering."),
 q(I,"The Atal Pension Yojana is mainly meant for...","Workers in the unorganised sector",["Government employees","Large companies","Foreign investors"],"It gives a pension after the age of 60 to people who have no other pension cover."),
 q(A,"Which institution is the apex bank for agriculture and rural development in India?","NABARD",["SIDBI","EXIM Bank","IDBI"],"NABARD is the National Bank for Agriculture and Rural Development."),
 q(A,"What does the RuPay card issued with a Jan Dhan account provide?","A debit card that comes with accident insurance cover",["A free credit line","Free air travel","A fixed deposit"],"Basic RuPay debit cards were given with Jan Dhan accounts, with accident insurance cover for eligible cards."),
]),
]
