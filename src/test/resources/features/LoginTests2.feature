Feature: Login testy

  Scenario: Úspešné prihlásenie
    Given open "url1"
    When prihlásim sa ako "standard_user" s heslom "secret_sauce"
    Then vidím hlavný zoznam produktov

  Scenario: Neúspešné prihlásenie
    Given open "url2"
    When prihlásim sa ako "locked_out_user" s heslom "secret_sauce"
    Then vidím chybovú správu "Epic sadface: Sorry, this user has been locked out.asdadssad"
    Then vidím chybovú správu "Epic sadface: Sorry, this user has been locked out."