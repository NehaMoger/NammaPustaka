package com.nammapustaka.utils

object Constants {
    const val USERS = "users"
    const val BOOKS = "books"
    const val BORROWS = "borrows"
    const val REVIEWS = "reviews"

    const val ROLE_TEACHER = "Teacher"
    const val ROLE_STUDENT = "Student"

    const val STATUS_AVAILABLE = "Available"
    const val STATUS_BORROWED = "Borrowed"

    const val BORROW_DAYS = 7

    const val GEMINI_API_KEY = "YOUR_GEMINI_API_KEY" // Placeholder
    const val SUMMARY_PROMPT = "Provide a short, engaging summary of the book titled '%s' by '%s'. The summary should be around 3-4 sentences long and suitable for students."
    const val AI_ASSISTANT_PROMPT = "For a book titled '%s' by '%s', provide: 1. A 3-sentence English summary. 2. A 3-sentence Kannada summary. 3. A suitable category (one word). Format: SummaryEN|SummaryKN|Category"
}
