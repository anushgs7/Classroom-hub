// Dynamic question editor for the lecturer quiz form.
const box = document.getElementById('questions');

function renumber() {
  box.querySelectorAll('.question').forEach((q, i) => {
    q.querySelector('.qnum').textContent = i + 1;
    q.querySelectorAll('input.correct').forEach(r => r.name = 'pick' + i);
    q.querySelector('.rm').hidden = box.children.length === 1;
  });
}
function wire(q) {
  const hidden = q.querySelector('input[name=qCorrect]');
  q.querySelectorAll('input.correct').forEach(r => r.addEventListener('change', () => hidden.value = r.value));
  q.querySelector('.rm').addEventListener('click', () => { q.remove(); renumber(); });
}
document.getElementById('addQ').addEventListener('click', () => {
  const q = box.firstElementChild.cloneNode(true);
  q.querySelectorAll('input[type=text], input:not([type])').forEach(i => i.value = '');
  q.querySelector('input[name=qCorrect]').value = 0;
  q.querySelectorAll('input.correct').forEach((r, i) => r.checked = i === 0);
  box.appendChild(q); wire(q); renumber();
  q.querySelector('input[name=qText]').focus();
});
box.querySelectorAll('.question').forEach(wire);
renumber();
