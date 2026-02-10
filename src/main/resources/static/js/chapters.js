const chapterList = document.getElementById('chapterList');
const loading = document.getElementById('loading');
const errorDiv = document.getElementById('error');
const bookTitle = document.getElementById('bookTitle');

const params = new URLSearchParams(window.location.search);
const bookId = params.get('bookId');

if (!bookId) {
    window.location.href = 'index.html';
}

async function loadChapters() {
    try {
        // Load book info
        const bookResponse = await fetch(`/api/books/${bookId}`);
        if (bookResponse.ok) {
            const book = await bookResponse.json();
            bookTitle.textContent = book.title;
        }

        // Load chapters
        const response = await fetch(`/api/books/${bookId}/chapters`);
        if (!response.ok) {
            throw new Error('Failed to load chapters.');
        }

        const chapters = await response.json();
        loading.hidden = true;

        if (chapters.length === 0) {
            showError('No chapters detected in the textbook.');
            return;
        }

        chapterList.innerHTML = chapters.map(chapter => `
            <a href="chat.html?bookId=${bookId}&chapterId=${chapter.id}" class="chapter-card">
                <div class="chapter-number">${chapter.number}</div>
                <div class="chapter-title">${escapeHtml(chapter.title)}</div>
            </a>
        `).join('');

    } catch (err) {
        loading.hidden = true;
        showError(err.message);
    }
}

function showError(message) {
    errorDiv.textContent = message;
    errorDiv.hidden = false;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

loadChapters();
