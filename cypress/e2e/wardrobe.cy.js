describe('Room wardrobe', () => {
  it('collects the piggy bank before inventory opens and plays the correct dialogue', () => {
    cy.visit('/nq1.html?id=Room');

    const roomCanvas = '#nag_event0';
    const wardrobeDoor = '#wd_door';
    const inventory = '.inventoryDialog';
    const introEnd = 'Össze kéne kaparnom kétezret a tagságira.';
    const pickupEnd = 'Azt hiszem erre most szükségem lesz.';

    const subtitle = (text) => cy.contains('.subtitle', text);
    const rememberCursor = (alias) => cy.get('body').invoke('css', 'cursor').as(alias, { type: 'static' });
    const waitForCursor = (alias) => cy.get(alias).then((cursor) => {
      let readySince;
      cy.get('body').should(($body) => {
        const now = Date.now();
        if ($body.css('cursor') !== cursor) {
          readySince = undefined;
        } else {
          readySince ??= now;
        }
        // The cursor can briefly return between commands in the same interaction.
        expect(readySince === undefined ? 0 : now - readySince).to.be.at.least(300);
      });
    });
    // Click relative to the stage canvas so the hotspots follow game scaling.
    const clickRoom = (x, y, button = 'left') => {
      return cy.get(roomCanvas).should('be.visible').then(($canvas) => {
        const { left, top, width, height } = $canvas[0].getBoundingClientRect();
        const canvas = cy.wrap($canvas);
        const point = [Math.round(width * x), Math.round(height * y)];
        canvas.trigger('mousemove', { clientX: left + point[0], clientY: top + point[1] });
        return button === 'right' ? canvas.rightclick(...point) : canvas.click(...point);
      });
    };

    subtitle(introEnd).should('be.visible');
    subtitle(introEnd).should('not.exist');
    cy.get(inventory).should('not.exist');
    rememberCursor('useCursor');

    clickRoom(0.54, 0.70);
    cy.get(wardrobeDoor).should('exist');
    waitForCursor('@useCursor');
    clickRoom(0.54, 0.70, 'right');
    rememberCursor('examineCursor');
    clickRoom(0.54, 0.70);
    subtitle(pickupEnd).should('be.visible');
    subtitle(pickupEnd).should('not.exist');
    waitForCursor('@examineCursor');

    cy.get('[aria-label="Open inventory"]').click();
    cy.get(`${inventory} .buttons .gwt-PushButton`).first().click();
    waitForCursor('@examineCursor');
    cy.get(`${inventory} .itemsPanel img`).should('have.length', 1).and('be.visible').click();
    subtitle('Ebben tartom a spórolt pénzem.').should('be.visible');
    subtitle('Csak tudnám hol van.').should('be.visible');
    subtitle('Csak tudnám hol van.').should('not.exist');
    waitForCursor('@examineCursor');
    cy.get(inventory).should('be.visible');
    cy.get('.gwt-PopupPanelGlass').click(75, 650);
    cy.get(inventory).should('not.exist');
    clickRoom(0.25, 0.49);
    subtitle('A tévém.').should('be.visible');
  });

  it('uses the key on the piggy bank while inventory stays open', () => {
    cy.intercept('GET', '/nq1.html*', (request) => {
      request.continue((response) => {
        response.body = response.body.replace(/<body[^>]*>/i, '$&<div id="beta" hidden></div>');
      });
    });
    cy.visit('/nq1.html?id=Room&inv=1');
    const inventory = '.inventoryDialog';
    const introEnd = 'Össze kéne kaparnom kétezret a tagságira.';
    cy.contains('.subtitle', introEnd).should('be.visible');
    cy.contains('.subtitle', introEnd).should('not.exist');

    cy.get('[aria-label="Open inventory"]').click();
    cy.get(`${inventory} .buttons .gwt-PushButton`).eq(1).click();
    cy.get(`${inventory} [data-item-id="SLEEVE_KEY"]`).click();
    cy.get(`${inventory} [data-item-id="SLEEVE"]`).click();

    cy.contains('.subtitle', 'Hát ez csak 1900 Forint.').should('be.visible');
    cy.contains('.subtitle', 'Kéne még egy százas').should('be.visible');
    cy.contains('.subtitle', 'Kéne még egy százas').should('not.exist');
    cy.get(inventory).should('be.visible');
    // The combination queues the mode reset and puzzle-state update after speech.
    cy.get('[aria-label="Switch interaction mode"]').should('be.visible');
    cy.get(`${inventory} .buttons .gwt-PushButton`).first().click();
    cy.get(`${inventory} [data-item-id="SLEEVE"]`).click();
    cy.contains('.subtitle', 'Ebben volt a pénzem.').should('be.visible');
  });
});
