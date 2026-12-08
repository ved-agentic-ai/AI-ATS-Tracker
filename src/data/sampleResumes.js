// Sample Candidate Profiles for Stockholm / Swedish Job Market

export const SAMPLE_RESUMES = {
  software_engineer: {
    title: "Software Engineer (Fullstack)",
    personalInfo: {
      fullName: "Alexander Lindqvist",
      jobTitle: "Senior Fullstack Engineer",
      email: "alexander.lindqvist@example.se",
      phone: "+46 70 123 4567",
      location: "Stockholm, Sweden",
      linkedin: "linkedin.com/in/alexander-lindqvist",
      github: "github.com/alex-lindqvist",
      website: "alexanderlindqvist.dev"
    },
    summary: "Passionate Fullstack Engineer with 6+ years of experience building scalable web applications and microservices in high-growth European tech companies. Expert in React, Node.js, TypeScript, and AWS cloud architecture. Proven track record of improving system performance by 40% and leading agile cross-functional teams in Stockholm.",
    experience: [
      {
        id: "exp-1",
        role: "Senior Software Engineer",
        company: "Nordic Tech Solutions AB",
        location: "Stockholm, Sweden",
        startDate: "2022-03",
        endDate: "Present",
        current: true,
        description: [
          "Architected and deployed microservices using Node.js, TypeScript, and Docker on AWS ECS, servicing over 1.5M monthly active users across Scandinavia.",
          "Designed responsive React + Next.js frontend applications with Redux Toolkit, improving page load speeds by 45% and boosting Lighthouse SEO scores to 98.",
          "Implemented CI/CD pipelines with GitHub Actions and Terraform, reducing deployment cycle times from 2 days to under 15 minutes.",
          "Mentored 4 junior engineers and introduced automated Jest & Cypress testing suites, raising code coverage from 60% to 88%."
        ]
      },
      {
        id: "exp-2",
        role: "Frontend Developer",
        company: "Stockholm Fintech Systems",
        location: "Stockholm, Sweden",
        startDate: "2019-06",
        endDate: "2022-02",
        current: false,
        description: [
          "Developed secure payment processing checkout UI in React, integrating BankID authentication and Klarna payment gateways.",
          "Optimized RESTful API endpoints and GraphQL schemas, reducing client-server latency by 30%.",
          "Collaborated closely with UX designers and product managers to roll out accessible component libraries adhering to WCAG 2.1 guidelines."
        ]
      }
    ],
    education: [
      {
        id: "edu-1",
        degree: "M.Sc. in Computer Science & Engineering",
        institution: "KTH Royal Institute of Technology",
        location: "Stockholm, Sweden",
        startDate: "2014-08",
        endDate: "2019-06"
      }
    ],
    skills: {
      technical: ["React", "TypeScript", "Node.js", "JavaScript (ES6+)", "Python", "GraphQL", "REST APIs", "AWS (S3, ECS, Lambda)", "Docker", "PostgreSQL", "MongoDB", "Git", "CI/CD"],
      soft: ["Agile/Scrum", "Technical Leadership", "Problem Solving", "Cross-functional Collaboration", "Code Reviews"],
      languages: ["English (Native / Full Professional)", "Swedish (Professional Working / C1)"]
    },
    certifications: [
      "AWS Certified Solutions Architect – Associate (2023)",
      "Certified ScrumMaster (CSM)"
    ],
    projects: [
      {
        id: "proj-1",
        name: "EcoTracker Sweden",
        description: "Open-source web dashboard tracking carbon footprint metrics for Nordic transport networks built with React and Tailwind CSS."
      }
    ]
  },
  product_manager: {
    title: "Product Manager (Tech/SaaS)",
    personalInfo: {
      fullName: "Elin Wallin",
      jobTitle: "Senior Product Manager",
      email: "elin.wallin@example.se",
      phone: "+46 72 987 6543",
      location: "Stockholm, Sweden",
      linkedin: "linkedin.com/in/elin-wallin-pm",
      website: "elinwallin.me"
    },
    summary: "Results-driven Product Manager with 7+ years of experience leading cross-functional squads in SaaS and Fintech products. Specialist in data-driven product roadmap planning, user research, A/B testing, and OKR execution. Successfully scaled digital products reaching 3M+ users across the Nordics.",
    experience: [
      {
        id: "exp-1",
        role: "Senior Product Manager",
        company: "Klarna Services AB",
        location: "Stockholm, Sweden",
        startDate: "2021-09",
        endDate: "Present",
        current: true,
        description: [
          "Owned product vision and execution for the Consumer Onboarding squad, driving a 22% increase in checkout conversion rate.",
          "Defined and tracked product KPIs using Mixpanel and Amplitude, conducting over 50 qualitative user interviews to refine features.",
          "Managed product backlogs and sprint goals for a team of 10 engineers, 2 UX designers, and 1 data analyst in an Agile environment."
        ]
      }
    ],
    education: [
      {
        id: "edu-1",
        degree: "B.Sc. in Industrial Engineering & Management",
        institution: "Stockholm School of Economics (SSE)",
        location: "Stockholm, Sweden",
        startDate: "2013-08",
        endDate: "2017-06"
      }
    ],
    skills: {
      technical: ["Product Strategy", "Roadmapping", "A/B Testing", "Mixpanel", "Jira / Confluence", "SQL", "User Research", "Wireframing (Figma)", "Agile / Scrum"],
      soft: ["Stakeholder Management", "Strategic Thinking", "Communication", "Data Analysis"],
      languages: ["Swedish (Native)", "English (Fluent)"]
    },
    certifications: ["Product Management Professional (PMP)", "Professional Scrum Product Owner (PSPO I)"],
    projects: []
  }
};
