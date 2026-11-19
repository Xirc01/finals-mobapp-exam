package compose.project.tutorapp.data.repository

import compose.project.tutorapp.domain.model.Tutor

internal val sampleTutors = listOf(
    Tutor(
        "tutor-1", "Maya Chen", "Northview High",
        listOf("Mathematics", "Physics"), "4.9",
        "I make tricky concepts feel simple. Let's work through it together.",
        "Mon–Fri, 3–5 PM", "Online"
    ),
    Tutor(
        "tutor-2", "Jordan Rivera", "Northview High",
        listOf("English", "History"), "4.8",
        "Writing, essays, and study strategies—let's find a way that clicks for you.",
        "Tue and Thu, 3–5 PM", "On campus"
    ),
    Tutor(
        "tutor-3", "Avery Patel", "Northview High",
        listOf("Chemistry", "Biology"), "5.0",
        "Patient science tutor who loves turning big topics into small steps.",
        "Weekends, 9 AM–5 PM", "Both"
    ),
    Tutor(
        "tutor-4", "Sam Brooks", "Northview High",
        listOf("Mathematics", "Computer Science"), "4.9",
        "From algebra to your first program, I'm happy to help you build confidence.",
        "Mon, Wed, Fri, 9 AM–5 PM", "Online"
    ),
    Tutor(
        "tutor-5", "Noah Williams", "Northview High",
        listOf("Spanish", "English"), "4.7",
        "Practice conversation and grammar in a relaxed, no-pressure session.",
        "Flexible schedule, 9 AM–5 PM", "Both"
    )
)
