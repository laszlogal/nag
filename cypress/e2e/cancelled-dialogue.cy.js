// Run against the fixture built with :nq1:gwtCompile -Pnq1DialogueTest.
const dialogueFixture = Cypress.expose('dialogueFixture') ? it : it.skip;

describe('Cancelled stage transition', () => {
  dialogueFixture('keeps Room controls, walking state and dialogue when Corridor is cancelled', () => {
    cy.visit('/dialogue-test.html?id=Room');
    cy.get('body').should('have.attr', 'data-cancelled-dialogue', 'passed');
    cy.get('body').should('have.attr', 'data-control-hero', 'passed');
  });
});
