function clickStage(x, y, button = 'left') {
  cy.get('#nag_event0').should('be.visible').then(([$canvas]) => {
    const { left, top, width, height } = $canvas.getBoundingClientRect();
    const offsetX = Math.round(width * x / 640);
    const offsetY = Math.round(height * y / 400);
    const canvas = cy.wrap($canvas);
    canvas.trigger('mousemove', { clientX: left + offsetX, clientY: top + offsetY });
    return button === 'right' ? canvas.rightclick(offsetX, offsetY) : canvas.click(offsetX, offsetY);
  });
}

describe('Room navigation', () => {
  it('returns from Corridor through the doorway without replaying the intro', () => {
    const intro = [
      'Szurdi már valószínűleg lenn van a klubban.',
      'Össze kéne kaparnom kétezret a tagságira.',
    ];
    const returnSubtitles = new Set();
    let observer;

    cy.visit('/nq1.html?id=Room');
    for (const line of intro) {
      cy.contains('.subtitle', line).should('be.visible');
    }
    cy.contains('.subtitle', intro[1]).should('not.exist');
    cy.get('body').should(($body) => expect($body.css('cursor')).to.match(/\) 4 0, auto$/));
    cy.get('body').invoke('css', 'cursor').as('useCursor', { type: 'static' });

    // Click through the doorway onto the G2–Corridor section of Room's walk graph.
    clickStage(536, 263);
    cy.get('#tvLayer').should('not.exist');
    cy.get('#fg').should('be.visible');
    cy.get('@useCursor').then((cursor) => cy.get('body').should('have.css', 'cursor', cursor));

    cy.document().then((doc) => {
      observer = new doc.defaultView.MutationObserver(() => {
        doc.querySelectorAll('.subtitle').forEach((label) => {
          returnSubtitles.add(label.textContent.trim());
        });
      });
      observer.observe(doc.body, { childList: true, characterData: true, subtree: true });
    });

    // Walk into the Room passage at the end of Corridor.
    clickStage(339, 294);
    cy.get('#tvLayer').should('exist');
    cy.get('#fg').should(([$canvas]) => {
      // Check for Norbi's feet at the doorway baseline on the transparent actor layer.
      const { width, height } = $canvas;
      const { data } = $canvas.getContext('2d').getImageData(
        Math.round(width * 490 / 640), Math.round(height * 255 / 400),
        Math.round(width * 45 / 640), Math.round(height * 17 / 400),
      );
      expect(data.some((value, index) => index % 4 === 3 && value >= 128),
        'Norbi is drawn at the Room doorway').to.be.true;
    });

    cy.get('@useCursor').then((cursor) => cy.get('body').should('have.css', 'cursor', cursor));
    clickStage(160, 196, 'right');
    clickStage(160, 196);
    cy.contains('.subtitle', 'A tévém.').should('be.visible').then(() => {
      observer.disconnect();
      for (const line of intro) {
        expect(returnSubtitles.has(line), line).to.be.false;
      }
    });
  });
});
