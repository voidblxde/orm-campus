import {answers, api, html} from './learning.js';
import {catalogView, quizView, resultView, scheduleView} from './views.js';

const page = document.querySelector('#page');
const student = document.querySelector('#student');
const notice = document.querySelector('#notice');
let noticeTimer;
let revision = 0;

function notify(message) {
    notice.textContent = message;
    clearTimeout(noticeTimer);
    noticeTimer = setTimeout(() => notice.textContent = '', 3500);
}

function errorText(error) {
    return error instanceof TypeError ? 'Не удалось получить данные. Проверьте соединение и повторите запрос.' : error.message;
}

async function catalog(user, courseId, lessonId) {
    const [courses, mine] = await Promise.all([api('/courses'), api(`${user}/courses`)]);
    if (!courses.length) return '<h1>Каталог</h1><p>Здесь появятся опубликованные курсы.</p>';
    const selected = courses.find(c => c.id === courseId) || courses.find(c => c.title === 'Основы Hibernate') || courses[0];
    const [course, tasks, quizzes, work] = await Promise.all([
        api(`/courses/${selected.id}`), api(`/assignments?courseId=${selected.id}`),
        api(`/quizzes?courseId=${selected.id}`), api(`${user}/submissions`)
    ]);
    return catalogView(courses, mine, course, {tasks, quizzes, work, lessonId});
}

async function content(tab, user, courseId, lessonId) {
    if (tab === 'schedule') {
        const courses = await api(`${user}/courses`);
        return scheduleView(await Promise.all(courses.map(c => api(`/courses/${c.id}`))));
    }
    if (tab === 'results') {
        const [work, results, tasks, quizzes] = await Promise.all([
            api(`${user}/submissions`), api(`${user}/quiz-results`), api('/assignments'), api('/quizzes')
        ]);
        return resultView(work, results, tasks, quizzes);
    }
    return catalog(user, courseId, lessonId);
}

async function render() {
    const current = ++revision;
    notice.textContent = '';
    const [tab = 'catalog', course, lesson] = (location.hash.slice(1) || 'catalog').split('/');
    document.querySelectorAll('nav a').forEach(link => {
        if (link.hash === '#' + tab) link.setAttribute('aria-current', 'page');
        else link.removeAttribute('aria-current');
    });
    page.innerHTML = '<div class="loading" role="status">Загрузка…</div>';
    try {
        if (!student.value) {
            const users = (await api('/users')).filter(item => item.role === 'STUDENT').sort((a, b) => a.id - b.id);
            if (current !== revision) return;
            if (!users.length) throw new Error('Создайте студента через API, затем обновите страницу.');
            student.replaceChildren(...users.map(item => new Option(item.name, item.id)));
            const saved = sessionStorage.getItem('campus.student');
            if (users.some(item => String(item.id) === saved)) student.value = saved;
            student.disabled = false;
        }
        document.querySelector('#avatar').textContent = student.selectedOptions[0].text
            .split(/\s+/).slice(0, 2).map(s => s.charAt(0)).join('');
        const markup = await content(tab, `/users/${student.value}`, Number(course), Number(lesson));
        // A slower request from the previous student or tab must never replace this screen.
        if (current !== revision) return;
        page.innerHTML = markup;
        const target = document.getElementById(`lesson-${Number(lesson)}`);
        if (target) target.scrollIntoView();
        else if (course && matchMedia('(max-width: 760px)').matches) document.querySelector('#course')?.scrollIntoView();
        else window.scrollTo(0, 0);
    } catch (error) {
        if (current === revision) {
            page.innerHTML = `<p role="alert">${html(errorText(error))}</p><button data-retry>Повторить</button>`;
        }
    }
}

async function run(button, operation) {
    const alert = button.parentElement.querySelector('[role=alert]');
    alert.textContent = '';
    button.disabled = true;
    try {
        await operation();
    } catch (error) {
        alert.textContent = errorText(error);
    } finally {
        button.disabled = false;
    }
}

page.addEventListener('click', event => {
    const button = event.target.closest('button');
    if (!button) return;
    const {start, enroll, method, retry} = button.dataset;
    if (retry !== undefined) render();
    if (start) run(button, async () => {
        const quiz = await api(`/quizzes/${start}`);
        button.outerHTML = quizView(quiz);
    });
    if (enroll) run(button, async () => {
        if (method === 'DELETE' && !confirm('Отписаться от курса? Занятия исчезнут из расписания.')) return;
        await api(`/courses/${enroll}/enroll?user=${student.value}`, method);
        if (button.isConnected) {
            await render();
            notify(method === 'POST' ? 'Вы записались на курс' : 'Вы отписались от курса');
        }
    });
});

page.addEventListener('submit', event => {
    event.preventDefault();
    const form = event.target;
    const {assignment, quiz} = form.dataset;
    const fields = new FormData(form);
    const studentId = Number(student.value);
    run(form.querySelector('button'), async () => {
        if (assignment) {
            const content = fields.get('content').trim();
            if (!content) throw new Error('Введите решение.');
            const work = await api(`/assignments/${assignment}/submit`, 'POST', {studentId, content});
            form.outerHTML = `<p role="status">Решение отправлено. <a href="#results">Посмотреть результаты</a></p>
                <p class="text">${html(work.content)}</p>`;
        } else {
            const result = await api(`/quizzes/${quiz}/submit`, 'POST', {studentId, answers: answers(fields)});
            form.outerHTML = `<p role="status">Правильных ответов: <strong>${result.score} из ${result.total}</strong></p>
                <button class="light" data-start="${quiz}">Пройти ещё раз</button>`;
        }
    });
});

student.addEventListener('change', () => {
    sessionStorage.setItem('campus.student', student.value);
    render();
});
window.addEventListener('hashchange', render);
render();
