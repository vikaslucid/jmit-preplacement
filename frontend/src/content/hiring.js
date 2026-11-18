/**
 * How the big recruiters select freshers. Kept as plain data so a faculty member can update it without touching the page.
 * Summarised from public preparation guides (see `sources`), checked November 2026. Companies change their process
 * every hiring cycle: the official notice always wins over this page.
 */
export const CHECKED = 'November 2026';

export const COMPANIES = [
  {
    id: 'tcs',
    name: 'TCS',
    headline: 'One national test (NQT), three outcomes: Ninja, Digital or Prime.',
    glance: [
      ['Entry test', 'TCS NQT (National Qualifier Test), taken online through the TCS NextStep / TCS iON portal'],
      ['Length', 'About 190 minutes, roughly 80 to 90 questions, in two parts: Foundation and Advanced'],
      ['Marking', 'No negative marking (guides agree); you cannot go back inside a section once you move on'],
      ['Who can apply', 'Engineering and computing graduates (B.E./B.Tech, MCA, M.Sc and similar). Eligibility notices usually say no pending backlogs at the time of selection'],
    ],
    stages: [
      ['Register', 'Apply on the TCS NextStep portal and book the NQT. Registration windows open several times a year.'],
      ['NQT: Foundation part', 'Numerical ability, verbal ability and reasoning, plus a basic programming-logic / coding component.'],
      ['NQT: Advanced part', 'Advanced quantitative and reasoning questions and a harder coding section. Guides say only candidates who attempt Advanced coding are considered for Digital or Prime.'],
      ['Technical interview', 'Programming basics, data structures, databases, operating systems, your final-year project. Digital and Prime interviews go deeper.'],
      ['Managerial and HR interview', 'Communication, teamwork, relocation and shift flexibility, why TCS, strengths and weaknesses.'],
      ['Document verification and offer', 'Marksheets and ID checks, then the offer.'],
    ],
    tracks: [
      ['Ninja', 'Mass-hiring entry role. Reported package about 3.4 LPA.'],
      ['Digital', 'Higher NQT score with a good Advanced coding result. Reported package about 7 LPA.'],
      ['Prime', 'Top NQT scores and strong coding; interviews also look for AI or data project work (see the AI, ML & Deep Learning topic). Reported package about 9 to 11 LPA.'],
    ],
    prepare: [
      ['Aptitude (numbers, reasoning, verbal)', 'Practise the Aptitude & Reasoning topic: percentages, profit and loss, speed and work, series, logic and verbal ability.', '/practice'],
      ['Programming logic and coding', 'Easy and Medium problems: loops, strings, arrays, basic hashing.', '/coding'],
      ['Technical interview', 'Practise the language and database topics, then the Interview prep section.', '/practice'],
      ['HR and managerial interview', 'Communication and soft-skills topics and the Interview prep section.', '/interview'],
      ['Timed practice', 'Use "Timed mock" on a topic level to get used to a running clock.', '/practice'],
    ],
  },
  {
    id: 'infosys',
    name: 'Infosys',
    headline: 'Several routes: Systems Engineer, Specialist Programmer and Power Programmer.',
    glance: [
      ['Routes', 'Campus drive, off-campus drive, the InfyTQ certification, and the HackWithInfy coding contest'],
      ['Eligibility', 'Reported as about 60% or 6.0 CGPA through the course with no active backlogs; check each notice'],
      ['Test for Systems Engineer', 'Online test with aptitude-style sections, then interviews'],
      ['Test for Specialist / Power Programmer', 'Mostly coding: guides describe about three coding problems in roughly 3 hours, with a data-structures-and-algorithms interview after it'],
    ],
    stages: [
      ['Apply', 'Through campus placement, the Infosys careers site (off-campus) or Infosys Springboard / InfyTQ.'],
      ['Online assessment', 'Systems Engineer: aptitude, logical reasoning and verbal sections. Specialist and Power Programmer: coding problems of rising difficulty.'],
      ['Technical interview', 'Programming concepts, data structures, databases and your projects. For Specialist and Power Programmer the interview is mostly algorithms and problem solving.'],
      ['HR interview', 'Communication, flexibility to relocate and work in shifts, teamwork.'],
      ['Offer', 'After verification of documents.'],
    ],
    tracks: [
      ['Systems Engineer (SE)', 'The mass-hiring role. Reported package about 3.6 LPA.'],
      ['Specialist Programmer (SP)', 'Heavier coding test and an algorithms interview; InfyTQ certification is preferred. Reported package about 6.5 LPA.'],
      ['Power Programmer (PP)', 'Top results in HackWithInfy or InfyTQ, then an advanced technical interview and HR. Reported package about 9.5 LPA.'],
    ],
    extras: [
      ['InfyTQ', 'Infosys’s own learning and certification platform. The certification round is about 3 hours: coding problems and programming multiple-choice questions in a language you pick.'],
      ['HackWithInfy', 'Infosys’s national coding contest. Candidates describe two online coding rounds, the first about 3 hours with three problems of easy, medium and hard level; strong performers are shortlisted for the Power Programmer track.'],
    ],
    prepare: [
      ['Aptitude and reasoning', 'Practise the Aptitude & Reasoning topic. It is needed for the Systems Engineer test.', '/practice'],
      ['Data structures and algorithms', 'The B.Tech pack in Coding: arrays, hashing, stacks, binary search, dynamic programming, graphs. Try the Medium and Hard problems.', '/coding'],
      ['Language and database basics', 'Practice topics with levels, then timed mocks.', '/practice'],
      ['Interviews', 'Interview prep and soft skills.', '/interview'],
    ],
  },
];

export const SOURCES = [
  ['TCS NQT 2026 exam pattern, sections, duration, marking (FACE Prep)', 'https://www.faceprep.in/article/tcs-exam-pattern/'],
  ['TCS NQT 2026: Ninja, Digital and Prime tracks explained (FACE Prep)', 'https://faceprep.in/article/tcs-ninja-2019-tcs-digital-2019-updates-tcs-recruitment-2019/'],
  ['TCS NQT September 2026 cycle notification summary (SarkariJobs)', 'https://www.sarkarijobs.com/tcs-nqt-2026-september-cycle-applications-close-september-2-for-ninja-digital-and-prime-roles/'],
  ['TCS NQT syllabus and exam pattern 2026, interview stages (FreshersHunt)', 'https://freshershunt.in/?p=54925'],
  ['Infosys recruitment pattern 2026: all hiring tracks (FACE Prep)', 'https://www.faceprep.in/article/infosys-recruitment-pattern-2018/'],
  ['InfyTQ 2026: registration, exam pattern, preparation (FACE Prep)', 'https://faceprep.in/article/infytq-2026-registration-exam-pattern-and-preparation/'],
  ['Infosys off-campus and referral process 2026 (FACE Prep)', 'https://www.faceprep.in/article/infosys-off-campus-referral-drive-phase-2/'],
  ['Infosys interview process, round by round (DesignGurus)', 'https://www.designgurus.io/answers/detail/what-is-the-infosys-interview-process-like-round-by-round'],
];
