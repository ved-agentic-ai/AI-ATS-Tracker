// Export Resume & Cover Letter to Native Microsoft Word (.docx) format using docx library

import { Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType, BorderStyle } from 'docx';

export async function exportResumeToDocx(resume, fileName = "Resume.docx") {
  if (!resume) return;

  const docChildren = [];

  // Header: Candidate Name
  docChildren.push(
    new Paragraph({
      text: resume.personalInfo?.fullName || "Candidate Name",
      heading: HeadingLevel.HEADING_1,
      alignment: AlignmentType.CENTER,
      spacing: { after: 100 }
    })
  );

  // Subheading: Job Title
  if (resume.personalInfo?.jobTitle) {
    docChildren.push(
      new Paragraph({
        children: [
          new TextRun({
            text: resume.personalInfo.jobTitle,
            bold: true,
            size: 24, // 12pt
            color: "333333"
          })
        ],
        alignment: AlignmentType.CENTER,
        spacing: { after: 120 }
      })
    );
  }

  // Contact Row: Email | Phone | Location | LinkedIn
  const contactParts = [];
  if (resume.personalInfo?.email) contactParts.push(resume.personalInfo.email);
  if (resume.personalInfo?.phone) contactParts.push(resume.personalInfo.phone);
  if (resume.personalInfo?.location) contactParts.push(resume.personalInfo.location);
  if (resume.personalInfo?.linkedin) contactParts.push(resume.personalInfo.linkedin);

  docChildren.push(
    new Paragraph({
      children: [
        new TextRun({
          text: contactParts.join("  |  "),
          size: 19, // 9.5pt
          color: "666666"
        })
      ],
      alignment: AlignmentType.CENTER,
      spacing: { after: 300 }
    })
  );

  // Helper to add section headers
  const addSectionHeader = (title) => {
    docChildren.push(
      new Paragraph({
        children: [
          new TextRun({
            text: title.toUpperCase(),
            bold: true,
            size: 22,
            color: "1E293B"
          })
        ],
        border: {
          bottom: {
            color: "94A3B8",
            space: 1,
            style: BorderStyle.SINGLE,
            size: 6
          }
        },
        spacing: { before: 240, after: 120 }
      })
    );
  };

  // 1. Professional Summary
  if (resume.summary) {
    addSectionHeader("Professional Summary");
    docChildren.push(
      new Paragraph({
        children: [
          new TextRun({
            text: resume.summary,
            size: 20
          })
        ],
        spacing: { after: 200 }
      })
    );
  }

  // 2. Work Experience
  if (Array.isArray(resume.experience) && resume.experience.length > 0) {
    addSectionHeader("Work Experience");
    resume.experience.forEach(exp => {
      // Role & Dates line
      docChildren.push(
        new Paragraph({
          children: [
            new TextRun({
              text: exp.role || "Position Title",
              bold: true,
              size: 21,
              color: "0F172A"
            }),
            new TextRun({
              text: ` — ${exp.company || "Company"} (${exp.location || ""})`,
              italic: true,
              size: 20,
              color: "475569"
            }),
            new TextRun({
              text: `\t${exp.startDate || ""} – ${exp.current ? "Present" : exp.endDate || ""}`,
              bold: true,
              size: 19,
              color: "64748B"
            })
          ],
          spacing: { before: 100, after: 60 }
        })
      );

      // Bullet points
      if (Array.isArray(exp.description)) {
        exp.description.forEach(bullet => {
          docChildren.push(
            new Paragraph({
              text: bullet,
              bullet: { level: 0 },
              spacing: { after: 60 }
            })
          );
        });
      }
    });
  }

  // 3. Technical & Core Skills
  if (resume.skills) {
    addSectionHeader("Skills & Competencies");

    if (Array.isArray(resume.skills.technical) && resume.skills.technical.length > 0) {
      docChildren.push(
        new Paragraph({
          children: [
            new TextRun({ text: "Technical Skills: ", bold: true, size: 20 }),
            new TextRun({ text: resume.skills.technical.join(", "), size: 20 })
          ],
          spacing: { after: 80 }
        })
      );
    }

    if (Array.isArray(resume.skills.soft) && resume.skills.soft.length > 0) {
      docChildren.push(
        new Paragraph({
          children: [
            new TextRun({ text: "Soft Skills & Management: ", bold: true, size: 20 }),
            new TextRun({ text: resume.skills.soft.join(", "), size: 20 })
          ],
          spacing: { after: 80 }
        })
      );
    }

    if (Array.isArray(resume.skills.languages) && resume.skills.languages.length > 0) {
      docChildren.push(
        new Paragraph({
          children: [
            new TextRun({ text: "Languages: ", bold: true, size: 20 }),
            new TextRun({ text: resume.skills.languages.join(" | "), size: 20 })
          ],
          spacing: { after: 120 }
        })
      );
    }
  }

  // 4. Education
  if (Array.isArray(resume.education) && resume.education.length > 0) {
    addSectionHeader("Education");
    resume.education.forEach(edu => {
      docChildren.push(
        new Paragraph({
          children: [
            new TextRun({ text: edu.degree || "Degree", bold: true, size: 20 }),
            new TextRun({ text: `, ${edu.institution || "Institution"} (${edu.location || ""})`, italic: true, size: 20 }),
            new TextRun({ text: `\t${edu.startDate || ""} – ${edu.endDate || ""}`, size: 19, color: "64748B" })
          ],
          spacing: { after: 80 }
        })
      );
    });
  }

  // Build Document
  const doc = new Document({
    sections: [
      {
        properties: {
          page: {
            margin: {
              top: 720, // 0.5 inch margins for standard ATS
              bottom: 720,
              left: 720,
              right: 720
            }
          }
        },
        children: docChildren
      }
    ]
  });

  const blob = await Packer.toBlob(doc);
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

// Export Cover Letter to DOCX
export async function exportCoverLetterToDocx(coverLetterText, fileName = "Cover_Letter.docx") {
  if (!coverLetterText) return;

  const paragraphs = coverLetterText.split("\n\n").map(para => {
    return new Paragraph({
      children: [
        new TextRun({
          text: para,
          size: 22
        })
      ],
      spacing: { after: 200 }
    });
  });

  const doc = new Document({
    sections: [
      {
        properties: {
          page: {
            margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 }
          }
        },
        children: paragraphs
      }
    ]
  });

  const blob = await Packer.toBlob(doc);
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
