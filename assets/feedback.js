// Feedback form: checks the two fields that can be wrong, sends JSON to /api/feedback,
// and says plainly what happened. Strings come from the form's data- attributes.
(() => {
  const form = document.getElementById("fb");
  if (!form) return;
  const S = form.dataset, done = document.getElementById("fb-done");
  const btn = form.querySelector("button[type=submit]"), status = form.querySelector(".status");
  const label = btn.textContent;
  const msg = form.elements.message, email = form.elements.email;

  function setError(input, text) {
    const err = document.getElementById(input.id + "-err");
    input.setAttribute("aria-invalid", text ? "true" : "false");
    err.textContent = text || "";
    err.hidden = !text;
  }
  const emailOk = v => !v || /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(v);

  // Clear an error as soon as the visitor fixes it.
  msg.addEventListener("input", () => { if (msg.value.trim().length >= 3) setError(msg, ""); });
  email.addEventListener("input", () => { if (emailOk(email.value.trim())) setError(email, ""); });
  email.addEventListener("blur", () => { if (!emailOk(email.value.trim())) setError(email, S.eEmail); });

  form.addEventListener("submit", async e => {
    e.preventDefault();
    status.textContent = ""; status.classList.remove("bad");
    const m = msg.value.trim(), em = email.value.trim();
    const bad = [];
    if (m.length < 3) { setError(msg, S.eMessage); bad.push(msg); }
    if (!emailOk(em)) { setError(email, S.eEmail); bad.push(email); }
    if (bad.length) { bad[0].focus(); return; }

    btn.disabled = true; btn.textContent = S.sending;
    const data = {
      type: form.elements.type.value, message: m, email: em,
      name: form.elements.name.value.trim(), device: form.elements.device.value.trim(),
      website: form.elements.website.value, lang: S.lang,
    };
    let ok = false, code = 0;
    try {
      const res = await fetch("/api/feedback", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(data) });
      code = res.status; ok = res.ok;
    } catch (_) { /* offline or blocked */ }
    btn.disabled = false; btn.textContent = label;

    if (ok) {
      form.reset(); form.hidden = true; done.hidden = false; done.focus();
    } else {
      status.classList.add("bad");
      status.innerHTML = code === 429 ? S.eLimit : S.eFail;
    }
  });

  document.getElementById("fb-again").addEventListener("click", () => {
    done.hidden = true; form.hidden = false; msg.focus();
  });
})();
