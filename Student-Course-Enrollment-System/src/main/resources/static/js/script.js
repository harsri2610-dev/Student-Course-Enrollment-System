document.addEventListener('DOMContentLoaded', () => {
  initSidebarToggle();
  initPasswordToggles();
  initConfirmModal();
  initDismissibleAlerts();
  initPasswordMatchCheck();
  initPreventDoubleSubmit();
});

function initSidebarToggle() {
  const menuBtn = document.querySelector('[data-sidebar-toggle]');
  const sidebar = document.querySelector('.sidebar');
  const backdrop = document.querySelector('.sidebar-backdrop');

  if (!menuBtn || !sidebar) return;

  const closeSidebar = () => {
    sidebar.classList.remove('open');
    if (backdrop) backdrop.classList.remove('open');
  };

  menuBtn.addEventListener('click', () => {
    sidebar.classList.toggle('open');
    if (backdrop) backdrop.classList.toggle('open');
  });

  if (backdrop) {
    backdrop.addEventListener('click', closeSidebar);
  }
}

function initPasswordToggles() {
  document.querySelectorAll('[data-toggle-password]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const targetId = btn.getAttribute('data-toggle-password');
      const input = document.getElementById(targetId);
      if (!input) return;

      const isPassword = input.type === 'password';
      input.type = isPassword ? 'text' : 'password';
      btn.setAttribute('aria-label', isPassword ? 'Hide password' : 'Show password');
      btn.innerHTML = isPassword
        ? '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"/><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/><line x1="1" y1="1" x2="23" y2="23"/></svg>'
        : '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>';
    });
  });
}

function initConfirmModal() {
  const modal = document.getElementById('confirmModal');
  if (!modal) return;

  const titleEl = document.getElementById('confirmModalTitle');
  const messageEl = document.getElementById('confirmModalMessage');
  const confirmBtn = document.getElementById('confirmModalAction');
  const cancelBtn = document.getElementById('confirmModalCancel');

  let pendingForm = null;

  const closeModal = () => {
    modal.classList.remove('open');
    pendingForm = null;
  };

  document.querySelectorAll('[data-confirm-trigger]').forEach((trigger) => {
    trigger.addEventListener('click', (event) => {
      event.preventDefault();
      const form = trigger.closest('form');
      if (!form) return;

      pendingForm = form;
      if (titleEl) {
        titleEl.textContent = trigger.getAttribute('data-confirm-title') || 'Please confirm';
      }
      if (messageEl) {
        messageEl.textContent = trigger.getAttribute('data-confirm-message') || 'Are you sure you want to proceed?';
      }
      if (confirmBtn) {
        confirmBtn.textContent = trigger.getAttribute('data-confirm-label') || 'Confirm';
      }
      modal.classList.add('open');
    });
  });

  if (confirmBtn) {
    confirmBtn.addEventListener('click', () => {
      if (pendingForm) {
        confirmBtn.disabled = true;
        pendingForm.submit();
      }
    });
  }

  if (cancelBtn) {
    cancelBtn.addEventListener('click', closeModal);
  }

  modal.addEventListener('click', (e) => {
    if (e.target === modal) closeModal();
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && modal.classList.contains('open')) {
      closeModal();
    }
  });
}

function initDismissibleAlerts() {
  document.querySelectorAll('[data-dismiss-alert]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const alert = btn.closest('.alert');
      if (alert) alert.remove();
    });
  });

  document.querySelectorAll('.alert[data-auto-dismiss]').forEach((alert) => {
    setTimeout(() => {
      alert.style.transition = 'opacity 0.3s ease';
      alert.style.opacity = '0';
      setTimeout(() => alert.remove(), 320);
    }, 6000);
  });
}

function initPasswordMatchCheck() {
  const groups = [
    { pass: 'regPassword', confirm: 'regConfirmPassword', hint: 'regPasswordMatch' },
    { pass: 'newPassword', confirm: 'confirmNewPassword', hint: 'newPasswordMatch' }
  ];

  groups.forEach(({ pass, confirm, hint }) => {
    const passEl = document.getElementById(pass);
    const confirmEl = document.getElementById(confirm);
    const hintEl = document.getElementById(hint);
    if (!passEl || !confirmEl || !hintEl) return;

    const update = () => {
      if (!confirmEl.value) {
        hintEl.textContent = '';
        return;
      }
      if (passEl.value === confirmEl.value) {
        hintEl.textContent = 'Passwords match';
        hintEl.style.color = '#059669';
      } else {
        hintEl.textContent = 'Passwords do not match';
        hintEl.style.color = '#DC2626';
      }
    };

    passEl.addEventListener('input', update);
    confirmEl.addEventListener('input', update);
  });
}

function initPreventDoubleSubmit() {
  document.querySelectorAll('form[data-submit-once]').forEach((form) => {
    form.addEventListener('submit', () => {
      const btn = form.querySelector('button[type="submit"]');
      if (btn && !btn.disabled) {
        setTimeout(() => { btn.disabled = true; }, 20);
      }
    });
  });
}
