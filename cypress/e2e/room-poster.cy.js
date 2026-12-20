function clickPoster(button = 'left') {
  cy.get('#nag_event0').should('be.visible').then(([$canvas]) => {
    const { left, top, width, height } = $canvas.getBoundingClientRect();
    const x = Math.round(width * 160 / 640);
    const y = Math.round(height * 85 / 400);
    const canvas = cy.wrap($canvas);
    canvas.trigger('mousemove', { clientX: left + x, clientY: top + y });
    return button === 'right' ? canvas.rightclick(x, y) : canvas.click(x, y);
  });
}

describe('Room poster', () => {
  it('plays both examine lines in order and refuses to take the poster down', () => {
    const introEnd = 'Össze kéne kaparnom kétezret a tagságira.';
    const firstLine = 'Prizönbrék, a kedvenc sorozatom.';
    const secondLine = 'Ha egyszer majd börtönbe kerülök, akkor tudni fogom, hogy kell kiszabadulni.';
    const refusal = 'Nekem ott tetszik ahol van, nem szedem le.';
    const subtitle = (text) => cy.contains('.subtitle', text);
    const waitForUse = () => cy.get('body')
      .should(($body) => expect($body.css('cursor')).to.match(/\) 4 0, auto$/));
    const waitForExamine = () => cy.get('body')
      .should(($body) => expect($body.css('cursor')).to.match(/\) 12 10, auto$/));

    cy.visit('/nq1.html?id=Room');
    subtitle(introEnd).should('be.visible');
    subtitle(introEnd).should('not.exist');
    waitForUse();

    clickPoster('right');
    waitForExamine();
    clickPoster();
    subtitle(firstLine).should('be.visible');
    subtitle(secondLine).should('be.visible');
    subtitle(secondLine).should('not.exist');
    waitForExamine();

    clickPoster('right');
    waitForUse();
    clickPoster();
    subtitle(refusal).should('be.visible');
  });
});
