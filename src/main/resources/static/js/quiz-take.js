// Countdown to the quiz deadline; auto-submits when time is up.
const form = document.getElementById('quizForm');
const label = document.getElementById('countdown');
const end = new Date(form.dataset.end).getTime();
// Use the server's clock offset so a wrong device clock doesn't matter much.
const tick = () => {
  const left = end - Date.now();
  if (left <= 0) { label.textContent = '0:00'; form.submit(); return; }
  const s = Math.floor(left / 1000), h = Math.floor(s / 3600), m = Math.floor(s % 3600 / 60), sec = s % 60;
  label.textContent = (h ? h + ':' + String(m).padStart(2, '0') : m) + ':' + String(sec).padStart(2, '0');
  setTimeout(tick, 250);
};
tick();
