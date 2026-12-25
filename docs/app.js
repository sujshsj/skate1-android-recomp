document.querySelectorAll('.copy-btn').forEach(btn => {
  btn.addEventListener('click', async () => {
    const text = btn.getAttribute('data-copy');
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      const prev = btn.textContent;
      btn.textContent = 'Copied';
      btn.setAttribute('aria-label', 'Copied to clipboard');
      setTimeout(() => {
        btn.textContent = prev;
        btn.removeAttribute('aria-label');
      }, 1500);
    } catch {
      const range = document.createRange();
      const target = btn.closest('tr')?.querySelector('.hash');
      if (target) {
        range.selectNodeContents(target);
        const sel = window.getSelection();
        sel.removeAllRanges();
        sel.addRange(range);
      }
      btn.textContent = 'Selected';
    }
  });
});

const path = location.pathname.replace(/\/+$/, '/');
document.querySelectorAll('.nav a[data-nav]').forEach(link => {
  const href = new URL(link.href).pathname.replace(/\/+$/, '/');
  if (href === path) {
    link.setAttribute('aria-current', 'page');
  }
});
