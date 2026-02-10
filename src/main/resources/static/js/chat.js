const chatMessages = document.getElementById('chatMessages');
const messageInput = document.getElementById('messageInput');
const sendBtn = document.getElementById('sendBtn');
const chapterTitle = document.getElementById('chapterTitle');
const backLink = document.getElementById('backLink');

const params = new URLSearchParams(window.location.search);
const bookId = params.get('bookId');
const chapterId = params.get('chapterId');

if (!bookId || !chapterId) {
    window.location.href = 'index.html';
}

backLink.href = `chapters.html?bookId=${bookId}`;

let conversationHistory = [];
let isStreaming = false;

// Load chapter info
async function loadChapterInfo() {
    try {
        const response = await fetch(`/api/books/${bookId}/chapters/${chapterId}`);
        if (response.ok) {
            const chapter = await response.json();
            chapterTitle.textContent = `Chapter ${chapter.number}: ${chapter.title}`;
        }
    } catch (err) {
        console.error('Failed to load chapter info:', err);
    }
}

// Send message
async function sendMessage(text) {
    if (!text.trim() || isStreaming) return;

    isStreaming = true;
    sendBtn.disabled = true;
    messageInput.disabled = true;

    // Add user message
    appendMessage('user', text);
    conversationHistory.push({ role: 'user', content: text });

    // Create assistant message placeholder
    const assistantDiv = appendMessage('assistant', '');
    const contentDiv = assistantDiv.querySelector('.message-content');

    try {
        const response = await fetch('/api/chat', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                bookId: bookId,
                chapterId: chapterId,
                message: text,
                history: conversationHistory.slice(-20) // Last 20 messages
            })
        });

        if (!response.ok) {
            throw new Error('Failed to get response');
        }

        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let fullResponse = '';

        while (true) {
            const { done, value } = await reader.read();
            if (done) break;

            const chunk = decoder.decode(value, { stream: true });
            fullResponse += chunk;
            contentDiv.innerHTML = formatMarkdown(fullResponse);
            chatMessages.scrollTop = chatMessages.scrollHeight;
        }

        conversationHistory.push({ role: 'assistant', content: fullResponse });

    } catch (err) {
        contentDiv.textContent = 'Sorry, something went wrong. Please try again.';
        console.error('Chat error:', err);
    } finally {
        isStreaming = false;
        sendBtn.disabled = false;
        messageInput.disabled = false;
        messageInput.focus();
    }
}

function appendMessage(role, content) {
    const div = document.createElement('div');
    div.className = `message ${role}`;
    div.innerHTML = `<div class="message-content">${formatMarkdown(content)}</div>`;
    chatMessages.appendChild(div);
    chatMessages.scrollTop = chatMessages.scrollHeight;
    return div;
}

function formatMarkdown(text) {
    if (!text) return '';
    // Basic markdown: bold, italic, code blocks, line breaks
    return text
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/```(\w*)\n([\s\S]*?)```/g, '<pre><code>$2</code></pre>')
        .replace(/`([^`]+)`/g, '<code>$1</code>')
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/\*(.+?)\*/g, '<em>$1</em>')
        .replace(/\n/g, '<br>');
}

// Event listeners
sendBtn.addEventListener('click', () => {
    sendMessage(messageInput.value);
    messageInput.value = '';
    autoResize();
});

messageInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendMessage(messageInput.value);
        messageInput.value = '';
        autoResize();
    }
});

// Auto-resize textarea
function autoResize() {
    messageInput.style.height = 'auto';
    messageInput.style.height = Math.min(messageInput.scrollHeight, 120) + 'px';
}

messageInput.addEventListener('input', autoResize);

// Quick action buttons
document.querySelectorAll('.btn-action').forEach(btn => {
    btn.addEventListener('click', () => {
        const prompt = btn.getAttribute('data-prompt');
        sendMessage(prompt);
    });
});

loadChapterInfo();
messageInput.focus();
