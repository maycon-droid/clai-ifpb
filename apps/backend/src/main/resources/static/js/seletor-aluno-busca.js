document.addEventListener("DOMContentLoaded", function () {
  const selects = document.querySelectorAll('select#aluno-id, select#alunoId, select#pei-id, select#pea-id');
  selects.forEach(function (sel) {
    if (sel.dataset.buscaAplicada) return;
    sel.dataset.buscaAplicada = "1";

    const opcoes = Array.from(sel.options)
      .filter(o => o.value && o.value.trim() !== "")
      .map(o => ({ value: o.value, label: o.text.trim() }));

    sel.style.display = "none";

    const wrap = document.createElement("div");
    wrap.className = "busca-aluno-wrapper";

    const input = document.createElement("input");
    input.type = "text";
    input.className = "busca-aluno-input";
    input.autocomplete = "off";
    input.placeholder = opcoes.length === 0
      ? "Nenhum estudante vinculado disponível para seleção"
      : "Digite o nome ou matrícula para filtrar...";
    if (opcoes.length === 0) input.disabled = true;

    const lista = document.createElement("div");
    lista.className = "busca-aluno-lista";

    const chip = document.createElement("div");
    chip.className = "busca-aluno-chip";
    chip.style.display = "none";

    function selecionar(op) {
      sel.value = op.value;
      sel.dispatchEvent(new Event("change", { bubbles: true }));
      input.style.display = "none";
      lista.classList.remove("aberta");
      chip.innerHTML = '<span>✓ ' + op.label + '</span><button type="button">Alterar</button>';
      chip.style.display = "flex";
      chip.querySelector("button").addEventListener("click", function () {
        sel.value = "";
        sel.dispatchEvent(new Event("change", { bubbles: true }));
        chip.style.display = "none";
        input.value = "";
        input.style.display = "block";
        input.focus();
        renderizar("");
      });
    }

    function renderizar(termo) {
      const q = (termo || "").toLowerCase().trim();
      const filtradas = q
        ? opcoes.filter(o => o.label.toLowerCase().includes(q))
        : opcoes;
      lista.innerHTML = "";
      if (filtradas.length === 0) {
        lista.innerHTML = '<div class="busca-aluno-item"><small>Nenhum estudante vinculado encontrado.</small></div>';
      } else {
        filtradas.forEach(op => {
          const item = document.createElement("div");
          item.className = "busca-aluno-item";
          const partes = op.label.split("—");
          item.innerHTML = '<strong>' + partes[0].trim() + '</strong>'
            + (partes.length > 1 ? '<small>' + partes.slice(1).join("—").trim() + '</small>' : '');
          item.addEventListener("mousedown", function (e) {
            e.preventDefault();
            selecionar(op);
          });
          lista.appendChild(item);
        });
      }
      lista.classList.add("aberta");
    }

    input.addEventListener("focus", () => renderizar(input.value));
    input.addEventListener("input", () => renderizar(input.value));
    input.addEventListener("blur", () => setTimeout(() => lista.classList.remove("aberta"), 150));

    wrap.appendChild(input);
    wrap.appendChild(lista);
    wrap.appendChild(chip);
    sel.parentNode.insertBefore(wrap, sel.nextSibling);

    if (sel.value) {
      const atual = opcoes.find(o => o.value === sel.value);
      if (atual) selecionar(atual);
    }
  });
});
