(function () {
    const root = document.documentElement;
    const savedTheme = localStorage.getItem('inactivearchive-theme');
    if (savedTheme) root.setAttribute('data-bs-theme', savedTheme);

    document.querySelectorAll('[data-theme-toggle]').forEach(function (button) {
        const updateIcon = function () {
            const dark = root.getAttribute('data-bs-theme') === 'dark';
            button.innerHTML = dark ? '<i class="bi bi-sun-fill"></i>' : '<i class="bi bi-moon-stars-fill"></i>';
            button.setAttribute('aria-label', dark ? 'Usar tema claro' : 'Usar tema escuro');
        };
        updateIcon();
        button.addEventListener('click', function () {
            const next = root.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
            root.setAttribute('data-bs-theme', next);
            localStorage.setItem('inactivearchive-theme', next);
            updateIcon();
        });
    });

    // Atalho "/" foca a busca, como em sistemas modernos.
    const search = document.querySelector('[data-search-input]');
    if (search) {
        document.addEventListener('keydown', function (event) {
            const tag = document.activeElement && document.activeElement.tagName;
            if (event.key === '/' && tag !== 'INPUT' && tag !== 'TEXTAREA' && tag !== 'SELECT') {
                event.preventDefault();
                search.focus();
            }
        });
    }

    // Modal de exclusão: preenche nome/pasta e aponta o formulário POST.
    const deleteModal = document.getElementById('modalExcluir');
    if (deleteModal) {
        deleteModal.addEventListener('show.bs.modal', function (event) {
            const button = event.relatedTarget;
            document.getElementById('excluirNome').textContent = button.dataset.nome || '';
            document.getElementById('excluirPasta').textContent = button.dataset.id || '';
            document.getElementById('formExcluir').action = '/alunos/excluir/' + button.dataset.id;
        });
    }

    // Mostrar/ocultar senha no login.
    const togglePassword = document.querySelector('[data-toggle-password]');
    if (togglePassword) {
        togglePassword.addEventListener('click', function () {
            const input = document.getElementById('password');
            const showing = input.type === 'text';
            input.type = showing ? 'password' : 'text';
            togglePassword.innerHTML = showing ? '<i class="bi bi-eye"></i>' : '<i class="bi bi-eye-slash"></i>';
        });
    }

    // Copiar CPF na tela de detalhes.
    document.querySelectorAll('[data-copy]').forEach(function (button) {
        button.addEventListener('click', async function () {
            try {
                await navigator.clipboard.writeText(button.dataset.copy);
                button.innerHTML = '<i class="bi bi-check-lg"></i> Copiado';
                setTimeout(function () { button.innerHTML = '<i class="bi bi-clipboard"></i> Copiar CPF'; }, 1800);
            } catch (e) { /* clipboard indisponível: mantém o texto visível para cópia manual */ }
        });
    });

    // Prévia de idade no formulário.
    const birthInput = document.getElementById('dataNascimento');
    const agePreview = document.getElementById('idadePreview');
    if (birthInput && agePreview) {
        const updateAge = function () {
            if (!birthInput.value) { agePreview.textContent = ''; return; }
            const birth = new Date(birthInput.value + 'T00:00:00');
            const today = new Date();
            let age = today.getFullYear() - birth.getFullYear();
            const monthDiff = today.getMonth() - birth.getMonth();
            if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < birth.getDate())) age--;
            agePreview.textContent = age >= 0 ? 'Idade atual: ' + age + ' anos' : 'Data no futuro — confira o ano.';
        };
        birthInput.addEventListener('change', updateAge);
        updateAge();
    }
})();
