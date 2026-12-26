### Consignes: 
* Ignorez les migrations BDD
* Ne pas modifier les classes qui ont un commentaire: `// WARN: Should not be changed during the exercise
`
* Pour lancer les tests (depuis le sous-répertoire `api`) :
  * unitaires: `mvnw test`
  * integration: `mvnw integration-test`
  * tous: `mvnw verify`

---

## Refactoring

Analyse préalable (dette technique, code smells, comportements à préserver) et plan d'implémentation : [page Notion](https://app.notion.com/p/Test-technique-de-Th-odo-442197a557ee807f9aa7d62c89633f56).

### Démarche

L'historique Git raconte la démarche, un commit par étape, toujours au vert :

1. **Filet de sécurité d'abord.** Les tests existants passaient même si on supprimait toute la logique métier. `OrderProcessingIntegrationTests` fige le comportement du code d'origine via l'API HTTP : un test par cas métier, avec le stock vérifié en base et les notifications vérifiées. Ces tests n'ont pas changé pendant le refactoring, à part le passage à une date fixe et le cas 404 (voir plus bas).
2. **`Clock` injecté** pour rendre les règles de date déterministes.
3. **Logique sortie du contrôleur** vers `OrderService` (`@Transactional`).
4. **Exceptions métier** traduites en HTTP par `ApiExceptionHandler`.
5. **Modèle riche** : les règles de stock, d'expiration et de saison sont portées par `Product`.
6. **Une Strategy par type de produit**, et suppression de `ProductService`.
7. **Nettoyage** et règles d'architecture vérifiées par ArchUnit.

### Deux sortes de tests

- **Le filet de sécurité** (`OrderProcessingIntegrationTests`) est écrit en premier, sur le code d'origine, et sert de preuve de non-régression. Il n'est touché que deux fois : pour passer à une date fixe (sans modifier aucune assertion) et pour le passage volontaire à la 404 (commit `feat:`). Aucun commit `refactor:` ne le modifie.
- **Les tests unitaires** (`ProductTest`, `*ProductHandlerTest`, `ArchitectureTest`) couvrent des classes créées pendant le refactoring. Ils arrivent dans le même commit que la classe qu'ils testent, et décrivent puis verrouillent la nouvelle conception.

### Architecture

```
controllers/   OrderController (HTTP uniquement), ApiExceptionHandler
services/      OrderService : cas d'usage « traiter une commande »
services/product/  ProductHandler + Normal / Seasonal / Expirable
entities/      Product (règles métier), ProductType, Order
exceptions/    OrderNotFoundException, InsufficientStockException
```

- Ajouter un type de produit revient à ajouter une implémentation de `ProductHandler`, sans toucher au code existant.
- `ArchitectureTest` empêche le contrôleur d'accéder aux repositories et le domaine de dépendre des couches supérieures.
- `NotificationService` reste dans `services/implementations` car on ne doit pas le modifier.

### Comportements conservés volontairement

Ces comportements surprennent au regard du cahier des charges. Ils sont couverts par des tests et n'ont pas été modifiés pour éviter toute régression. Ils sont à valider avec le métier :

- **Bornes de saison exclusives** : le premier et le dernier jour de la saison, un produit SEASONAL n'est pas vendu, même s'il est en stock.
- **EXPIRABLE en rupture mais non expiré** : le client reçoit une notification d'*expiration* au lieu d'une notification de délai.
- **Expiration le jour même** : un produit dont la date d'expiration est aujourd'hui est considéré comme expiré.
- **SEASONAL avant le début de la saison** : si le réapprovisionnement arriverait après la fin de saison, le stock existant est remis à 0.
- **Type de produit inconnu** : le produit est ignoré. C'est maintenant tracé par un log WARN. C'est aussi pour cette raison que la colonne `type` reste une `String` : `@Enumerated` ferait échouer le chargement de toute la commande.

### Changement de comportement

- **Commande inexistante** : l'API renvoie maintenant une **404** avec un message, au lieu d'une erreur 500 (`NoSuchElementException` non gérée).
- **Produit sans type** (`type` à `null`) : avant, il provoquait une `NullPointerException`, donc une erreur 500, et les produits déjà traités restaient modifiés en base, faute de transaction. Il est maintenant ignoré, comme un type inconnu, avec un log WARN, et le reste de la commande est traité.

### Pistes suivantes

- Clarifier avec le métier les comportements listés ci-dessus.
- Gérer des quantités par ligne de commande, ce qui demande de modifier `Order`.
- Gérer les accès concurrents au stock (verrou optimiste avec `@Version`).
