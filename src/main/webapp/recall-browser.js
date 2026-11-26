for (const browser of document.querySelectorAll("[data-recall-browser]")) {
    const inspector = browser.querySelector("[data-recall-inspector]");
    const inspectorContent = inspector.querySelector("[data-inspector-content]");
    const wideScreen = window.matchMedia("(min-width: 68rem)");
    const records = Array.from(browser.querySelectorAll("[data-recall-details]"), disclosure => ({
        disclosure,
        row: disclosure.closest("tr"),
        panel: disclosure.querySelector("[data-recall-content]")
    }));

    let selected = records.find(record => record.disclosure.open) ?? records[0];
    let displayed;

    function showSelection() {
        if (displayed) {
            displayed.disclosure.append(displayed.panel);
            displayed.row.classList.remove("is-inspected");
            displayed = undefined;
        }

        inspector.hidden = !wideScreen.matches;
        browser.classList.toggle("has-inspector", wideScreen.matches);
        if (!wideScreen.matches) {
            return;
        }

        for (const record of records) {
            record.disclosure.open = record === selected;
        }
        selected.row.classList.add("is-inspected");
        inspectorContent.append(selected.panel);
        inspector.scrollTop = 0;
        displayed = selected;
    }

    for (const record of records) {
        record.disclosure.querySelector("summary").addEventListener("click", event => {
            selected = record;
            if (wideScreen.matches) {
                event.preventDefault();
                if (displayed !== record) {
                    showSelection();
                }
            }
        });
    }

    wideScreen.addEventListener("change", showSelection);
    showSelection();
}
