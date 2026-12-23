const entities = {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'};

export function html(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => entities[char]);
}

export function schedule(courses) {
    return courses.flatMap(course => course.modules.flatMap(module => module.lessons
        .filter(lesson => lesson.startsAt)
        .map(lesson => ({...lesson, courseId: course.id, course: course.title}))))
        .sort((a, b) => Date.parse(a.startsAt) - Date.parse(b.startsAt));
}

export function answers(entries) {
    return Object.fromEntries(Array.from(entries, ([id, value]) => [id, Number(value)]));
}

export async function api(path, method = 'GET', data) {
    const response = await fetch('/api' + path, {
        method,
        headers: data ? {'Content-Type': 'application/json'} : {},
        body: JSON.stringify(data)
    });
    const text = await response.text();
    if (!response.ok) {
        let message;
        try {
            message = JSON.parse(text).message;
        } catch {
            // A proxy can return an HTML error page instead of API JSON.
        }
        throw new Error(message || `Ошибка сервера (${response.status}). Повторите запрос позже.`);
    }
    return text ? JSON.parse(text) : null;
}
