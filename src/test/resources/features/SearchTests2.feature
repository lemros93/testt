Feature: Inventory testy

  Scenario: Pridanie produktu do košíka
    Given open "url3"
    When prihlásim sa ako "standard_user" s heslom "secret_sauce"
    And pridám prvý produkt do košíka
    Then ikona košíka ukazuje "1" produkt
    Then ikona košíka ukazuje "12b" produkt