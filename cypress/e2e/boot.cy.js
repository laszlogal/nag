describe('Game startup', () => {
  it('loads the compiled game and mounts its interface', () => {
    cy.visit('/nq1.html');
    cy.title().should('eq', "Norbi's Quest 1");
    cy.get('.nagGame').should('be.visible');
    // Screens are absolutely positioned, so their container may have zero height.
    cy.get('#zoomable').should('exist');
    cy.get('.floatButton').first().should('be.visible');
    cy.get('.buttonPanel').should('exist');
  });
});
