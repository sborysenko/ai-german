const dropZone = document.getElementById('dropZone');
const fileInput = document.getElementById('fileInput');
const selectedFile = document.getElementById('selectedFile');
const fileName = document.getElementById('fileName');
const removeFile = document.getElementById('removeFile');
const uploadBtn = document.getElementById('uploadBtn');
const progress = document.getElementById('progress');
const progressText = document.getElementById('progressText');
const errorDiv = document.getElementById('error');

let currentFile = null;

// Drag and drop handlers
dropZone.addEventListener('dragover', (e) => {
    e.preventDefault();
    dropZone.classList.add('drag-over');
});

dropZone.addEventListener('dragleave', () => {
    dropZone.classList.remove('drag-over');
});

dropZone.addEventListener('drop', (e) => {
    e.preventDefault();
    dropZone.classList.remove('drag-over');
    const files = e.dataTransfer.files;
    if (files.length > 0 && files[0].type === 'application/pdf') {
        selectFile(files[0]);
    } else {
        showError('Please select a PDF file.');
    }
});

// File input handler
fileInput.addEventListener('change', () => {
    if (fileInput.files.length > 0) {
        selectFile(fileInput.files[0]);
    }
});

// Remove file handler
removeFile.addEventListener('click', () => {
    currentFile = null;
    selectedFile.hidden = true;
    uploadBtn.disabled = true;
    fileInput.value = '';
    dropZone.style.display = '';
});

// Upload handler
uploadBtn.addEventListener('click', async () => {
    if (!currentFile) return;

    uploadBtn.disabled = true;
    progress.hidden = false;
    errorDiv.hidden = true;

    const formData = new FormData();
    formData.append('pdf', currentFile);

    try {
        progressText.textContent = 'Uploading PDF...';
        const response = await fetch('/api/books/upload', {
            method: 'POST',
            body: formData
        });

        if (!response.ok) {
            throw new Error('Upload failed. Please try again.');
        }

        progressText.textContent = 'Analyzing textbook structure...';
        const data = await response.json();

        // Redirect to chapters page
        window.location.href = `chapters.html?bookId=${data.bookId}`;
    } catch (err) {
        showError(err.message);
        uploadBtn.disabled = false;
        progress.hidden = true;
    }
});

function selectFile(file) {
    currentFile = file;
    fileName.textContent = file.name;
    selectedFile.hidden = false;
    uploadBtn.disabled = false;
    dropZone.style.display = 'none';
    errorDiv.hidden = true;
}

function showError(message) {
    errorDiv.textContent = message;
    errorDiv.hidden = false;
}
