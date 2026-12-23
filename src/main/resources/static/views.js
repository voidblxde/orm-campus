import {html, schedule} from './learning.js';

const formatter = new Intl.DateTimeFormat('ru-RU', {dateStyle: 'long', timeStyle: 'short'});
const date = value => value ? formatter.format(new Date(value)) : 'Дата пока не назначена';
const catalogLink = '<a href="#catalog">Открыть каталог</a>';

function grade(work, task) {
    return work.score == null ? 'На проверке' : `${work.score} из ${task.maxScore}`;
}

function solution(work) {
    return `<p class="text">${html(work.content)}</p>
        ${work.feedback ? `<strong>Комментарий преподавателя</strong><p class="text">${html(work.feedback)}</p>` : ''}`;
}

export function assignmentView(task, work, enrolled = true) {
    const expired = task.dueDate && Date.parse(task.dueDate) < Date.now();
    let response = '<p>Запишитесь на курс, чтобы отправить решение.</p>';
    if (work) {
        response = `<strong class="status">${grade(work, task)}</strong>${solution(work)}`;
    } else if (expired) {
        response = '<p>Срок сдачи прошёл.</p>';
    } else if (enrolled) {
        response = `<form data-assignment="${task.id}">
            <label>Ваше решение<textarea name="content" rows="5" maxlength="10000" required></textarea></label>
            <p class="muted">Отправить решение можно только один раз.</p>
            <button>Отправить решение</button><p role="alert"></p>
        </form>`;
    }
    return `<section class="task">
        <h4>Задание: ${html(task.title)}</h4>
        <p class="muted">Максимум баллов: ${task.maxScore}${task.dueDate ? `. Сдать до ${date(task.dueDate)}` : ''}</p>
        <p class="text">${html(task.description)}</p>${response}
    </section>`;
}

export function quizView(quiz) {
    if (!quiz.questions.length) return '<p>Вопросы ещё не добавлены.</p>';
    return `<form data-quiz="${quiz.id}">${quiz.questions.map((q, index) => `
        <fieldset><legend>${index + 1}. ${html(q.text)}</legend>
        ${q.options.map(option => `<label class="option">
            <input type="radio" required name="${q.id}" value="${option.id}">${html(option.text)}
        </label>`).join('')}</fieldset>`).join('')}
        <button>Завершить викторину</button><p role="alert"></p></form>`;
}

function moduleView(module, index, state) {
    const {tasks, work, quizzes, enrolled, lessonId} = state;
    const lessons = module.lessons.map(lesson => {
        const assigned = tasks.filter(task => task.lessonId === lesson.id);
        return `<details id="lesson-${lesson.id}" ${lesson.id === lessonId ? 'open' : ''}>
            <summary><span>${html(lesson.title)}${assigned.length ? '<small>С заданием</small>' : ''}</span>
                <time>${date(lesson.startsAt)}</time></summary>
            <div class="inside"><p class="text">${html(lesson.content)}</p>
            ${assigned.map(task => assignmentView(task, work.find(w => w.assignmentId === task.id), enrolled)).join('')}
            </div></details>`;
    }).join('');
    const quiz = quizzes.find(item => item.moduleId === module.id);
    return `<section class="module"><h3><span>${index + 1}</span> ${html(module.title)}</h3>
        ${lessons || '<p>Уроков пока нет.</p>'}
        ${quiz ? `<div class="quiz"><strong>Викторина: ${html(quiz.title)}</strong>
            ${enrolled ? `<button class="light" data-start="${quiz.id}">Начать викторину</button>` : '<span>Доступна после записи</span>'}
            <p role="alert"></p></div>` : ''}</section>`;
}

export function catalogView(courses, mine, course, state) {
    const enrolled = mine.some(item => item.id === course.id);
    const list = courses.map(item => `<a href="#catalog/${item.id}" ${item.id === course.id ? 'aria-current="true"' : ''}>
        <strong>${html(item.title)}</strong><span>${html(item.teacherName)}</span>
        ${mine.some(c => c.id === item.id) ? '<small>Вы записаны</small>' : ''}</a>`).join('');
    const tags = course.tags.map(tag => `<span>${html(tag.name)}</span>`).join('');
    return `<div class="catalog"><aside><h2>Все курсы <span>${courses.length}</span></h2>${list}</aside>
        <article id="course">
            <div class="cover">
                <div class="stack" aria-hidden="true"><i></i><i></i><i></i></div>
                <div class="tags">${tags}</div><h1>${html(course.title)}</h1>
                <p>${html(course.description)}</p>
                <p>Преподаватель: <strong>${html(course.teacherName)}</strong></p>
                <div class="actions">${enrolled ? '<strong>Вы записаны</strong>' : ''}
                    <button data-enroll="${course.id}" data-method="${enrolled ? 'DELETE' : 'POST'}">
                        ${enrolled ? 'Отписаться' : 'Записаться на курс'}</button>
                    <p role="alert"></p>
                </div>
            </div>
            <h2>Программа курса</h2>
            ${course.modules.map((m, i) => moduleView(m, i, {...state, enrolled})).join('') || '<p>Программа пока не опубликована.</p>'}
        </article></div>`;
}

export function scheduleView(courses) {
    const rows = schedule(courses).map(lesson => `
        <a class="row" href="#catalog/${lesson.courseId}/${lesson.id}">
            <span><strong>${html(lesson.title)}</strong><small>${html(lesson.course)}</small></span>
            <time>${date(lesson.startsAt)}</time></a>`).join('');
    return `<h1>Расписание</h1><p>Занятия по вашим курсам. Часовой пояс: ${formatter.resolvedOptions().timeZone}.</p>
        ${rows || `<p>Запланированных занятий пока нет. ${catalogLink}</p>`}`;
}

export function resultView(work, results, tasks, quizzes) {
    const assignments = work.map(item => {
        const task = tasks.find(t => t.id === item.assignmentId);
        return `<details><summary>${html(task.title)}<strong class="status">${grade(item, task)}</strong></summary>
            <div class="inside">${solution(item)}</div></details>`;
    }).join('');
    const attempts = results.slice().sort((a, b) => Date.parse(b.takenAt) - Date.parse(a.takenAt))
        .map(item => `<div class="row">
            <span>${html(quizzes.find(q => q.id === item.quizId)?.title)}<small>${date(item.takenAt)}</small></span>
            <strong class="status">${item.score} из ${item.total}</strong></div>`).join('');
    return `<h1>Результаты</h1><h2>Решения</h2>${assignments || '<p>Вы ещё не отправляли решений.</p>'}
        <h2>Викторины</h2>${attempts || '<p>Вы ещё не проходили викторин.</p>'}
        ${!attempts && !assignments ? catalogLink : ''}`;
}
