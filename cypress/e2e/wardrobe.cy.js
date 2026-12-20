// Room's foreground canvas contains Norbi's sprite with transparency around it.
function norbiBounds(canvas) {
  const { width, height } = canvas;
  const { data } = canvas.getContext('2d').getImageData(0, 0, width, height);
  let left = width;
  let right = -1;
  let top = height;
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      if (data[(y * width + x) * 4 + 3] < 128) continue;
      left = Math.min(left, x);
      right = Math.max(right, x);
      top = Math.min(top, y);
    }
  }
  expect(right, 'Norbi is drawn').to.be.at.least(left);
  return { centerX: (left + right) / (2 * width), top: top / height };
}

describe('Room wardrobe', () => {
  it('picks up the piggy bank, stands up, and walks away', () => {
    cy.visit('/nq1.html?id=Room');

    const roomCanvas = '#nag_event0';
    const foreground = '#fg';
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
    let squatTop;
    cy.get(foreground).then(([$canvas]) => {
      squatTop = norbiBounds($canvas).top;
    });
    subtitle(pickupEnd).should('not.exist');
    waitForCursor('@examineCursor');
    let standingX;
    cy.get(foreground).should(([$canvas]) => {
      const { top } = norbiBounds($canvas);
      expect(top, 'standing sprite reaches higher than the squat').to.be.lessThan(squatTop - 0.04);
    }).then(([$canvas]) => {
      standingX = norbiBounds($canvas).centerX;
    });

    cy.get('[aria-label="Open inventory"]').click();
    cy.get(`${inventory} .buttons .gwt-PushButton`).first().click();
    waitForCursor('@examineCursor');
    cy.get(`${inventory} [data-item-id="SLEEVE"]`).should('have.length', 1).and('be.visible').click();
    subtitle('Ebben tartom a spórolt pénzem.').should('be.visible');
    subtitle('Csak tudnám hol van.').should('be.visible');
    subtitle('Csak tudnám hol van.').should('not.exist');
    waitForCursor('@examineCursor');
    cy.get(inventory).should('be.visible');
    cy.get('.gwt-PopupPanelGlass').click(75, 650);
    cy.get(inventory).should('not.exist');
    clickRoom(0.25, 0.49);
    subtitle('A tévém.').should('be.visible');
    cy.get(foreground).should(([$canvas]) => {
      expect(norbiBounds($canvas).centerX, 'Norbi moved left toward the TV')
        .to.be.lessThan(standingX - 0.15);
    });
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
