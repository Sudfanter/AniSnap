let currentSlots = 2;
const MAX_SLOTS = 4;

function addSlot() {
    if (currentSlots < MAX_SLOTS) {
        currentSlots++;
        const grid = document.getElementById('upload-grid');
        const newSlot = document.createElement('div');
        newSlot.className = "slot border-2 border-dashed border-slate-600 rounded-lg p-4 text-center flex flex-col items-center justify-center min-h-[160px]";
        newSlot.innerHTML = `
      <input type="file" accept="image/*" class="hidden" onchange="previewImage(this)">
      <button type="button" onclick="this.previousElementSibling.click()" class="bg-indigo-600 hover:bg-indigo-500 text-sm px-4 py-2 rounded font-medium">Upload Image ${currentSlots}</button>
      <img class="preview hidden max-h-28 rounded mt-3 border border-slate-500" alt="Preview ${currentSlots}"/>
    `;
        grid.appendChild(newSlot);
    }

    if (currentSlots === MAX_SLOTS) {
        document.getElementById('add-btn').style.display = 'none';
    }
}

function previewImage(input) {
    if (input.files && input.files[0]) {
        const reader = new FileReader();
        reader.onload = function (e) {
            const img = input.nextElementSibling.nextElementSibling;
            img.src = e.target.result;
            img.classList.remove('hidden');
        }
        reader.readAsDataURL(input.files[0]);
    }
}

async function handleUpload(event) {
    event.preventDefault();
    const inputs = document.querySelectorAll('.slot input[type="file"]');
    const formData = new FormData();
    let fileCount = 0;

    inputs.forEach(input => {
        if (input.files[0]) {
            formData.append('files', input.files[0]);
            fileCount++;
        }
    });

    if (fileCount < 2 || fileCount > 4) {
        alert('Please upload between 2 and 4 images.');
        return;
    }

    document.getElementById('loader').classList.remove('hidden');
    document.getElementById('results').classList.add('hidden');

    try {
        const response = await fetch('http://localhost:8080/api/v1/anisnap/analyze', {
            method: 'POST',
            body: formData
        });

        const data = await response.json();
        document.getElementById('loader').classList.add('hidden');

        if (!response.ok) {
            alert(data.error || 'Failed to process images.');
            return;
        }

        renderResults(data);
    } catch (err) {
        document.getElementById('loader').classList.add('hidden');
        alert('Backend connection error: ' + err.message);
    }
}

function renderResults(data) {
    const container = document.getElementById('results');
    container.innerHTML = `<h2 class="text-xl font-bold mb-4 text-emerald-400">Analysis Results</h2>`;

    data.results.forEach((res, index) => {
        const item = document.createElement('div');
        item.className = "mb-6 p-4 bg-slate-900 rounded-lg border border-slate-700";
        item.innerHTML = `
      <h3 class="font-bold text-lg text-indigo-300 mb-2">Image ${index + 1}</h3>
      <p><strong>Anime Title:</strong> ${res.traceMoe.filename || 'Unknown'}</p>
      <p><strong>Episode:</strong> ${res.traceMoe.episode || 'N/A'}</p>
      <p><strong>Similarity Match:</strong> ${(res.traceMoe.similarity * 100).toFixed(1)}%</p>
      <div class="mt-3 p-3 bg-slate-800 rounded text-slate-300 text-sm">
        <strong>Visual Style Summary (Hugging Face AI):</strong> ${res.aiStyleAnalysis}
      </div>
    `;
        container.appendChild(item);
    });

    container.classList.remove('hidden');
}