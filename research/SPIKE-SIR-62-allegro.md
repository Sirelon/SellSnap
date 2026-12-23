# SIR-62 spike: can SellSnap publish to Allegro

Date: 2026-12-13. Sources: Allegro's OpenAPI spec
(`https://developer.allegro.pl/swagger.yaml`, downloaded and searched), and Allegro's own
developer and help pages, each linked below. Pages marked **(opened in the spike)** were fetched and
quoted directly; the rest were opened by a research agent and are quoted from its notes.

## Bottom line

**SellSnap cannot publish for its sellers on Allegro.** SellSnap's sellers are private people, and
Allegro does not let a private account create or edit offers through its API. Private sellers are
sent to Allegro Lokalnie, which has no public API. SIR-63 (Allegro provider) is blocked for the
audience SellSnap has today.

An Allegro provider would only serve sellers with an Allegro **company** account (konto firmowe),
and SellSnap itself would need a company account to hold the API key.

## The rules that decide it

1. **Private accounts cannot list through the API (since 2022-07-27).** **(opened in the spike)**
   https://developer.allegro.pl/news/od-dzis-oferty-przez-api-moga-wystawiac-i-edytowac-tylko-uzytkownicy-z-kontem-firmowym-9gRePwXxGiP:
   "wyłączyliśmy dziś możliwość wystawiania i edycji ofert przez API dla użytkowników z kontem
   zwykłym. Aby dalej wystawiać oferty na Allegro, zmień status swojego konta na firmowe."
2. **Private sellers are sent to Allegro Lokalnie.** **(opened in the spike)**
   https://developer.allegro.pl/news/od-12-lipca-2022-oferty-przez-api-beda-mogly-wystawiac-i-edytowac-tylko-konta-firmowe-aMGXmOdyXhq:
   "Jeśli sprzedajesz prywatnie – wystaw swoje oferty na Allegro Lokalnie." The reason given is the
   EU consumer-protection directive: buyers must know whether they buy from a business or a person.
3. **A new API key needs a company account.** **(opened in the spike)**
   https://developer.allegro.pl/faq: "nowy klucz REST API wygenerujesz wyłącznie na koncie
   firmowym. Jeśli korzystasz z klucza na koncie zwykłym, masz czas do końca marca 2027 r." The
   terms change that introduced this takes effect on 2026-12-17:
   https://developer.allegro.pl/news/17-grudnia-zaktualizujemy-regulamin-allegro-rest-api-lLwV1dVLAcb.
4. **Allegro Lokalnie has no public API.** No Lokalnie endpoint exists in the spec, and none was
   found on developer.allegro.pl. Not verified against an official statement: Allegro's community
   threads on the topic answer 403 to automated clients.

## What a company-account provider would involve

Kept for the day the audience includes businesses (SIR-124, professional resellers).

**Auth.** OAuth authorization code with optional PKCE (`S256`); with PKCE the token call sends
`client_id` and `code_verifier`, no secret. The access token lives 12 hours; the refresh token is
single-use and lives 3 months. Spec: `bearer-token-for-user`, `authorizationUrl:
https://allegro.pl/auth/oauth/authorize`. Tutorial:
https://developer.allegro.pl/tutorials/authentication-and-authorization-m09BlVyo7iY. A public app
is verified by Allegro after its first 5 users, and no new users can connect until Allegro decides:
https://developer.allegro.pl/tutorials/poziomy-dostepu-aplikacji-1no20nGEqhR.

**Offer.** `POST /sale/product-offers` (`SaleProductOfferRequestV1`, scope
`allegro:api:sale:offers:write`). It may answer `202` with a `Location` to poll.
- `name`: "between 12 and 75 characters (including spaces) and consist of at least 3 words".
- `sellingMode.format`: `BUY_NOW`, `AUCTION` or `ADVERTISEMENT`.
- `stock` is required.
- `publication.status`: `INACTIVE` (draft), `ACTIVATING`, `ACTIVE`, `ENDED`.
- `location`: `city`, `countryCode`, `postCode` (`XX-XXX` for PL), and `province`, which is
  mandatory for PL and is one of 16 voivodeship codes (`MAZOWIECKIE`, ...).
- `delivery.shippingRates` and `afterSalesServices` (`impliedWarranty`, `returnPolicy`,
  `warranty`) reference definitions the seller created beforehand, by id or name.
- `productSet[].product`: a catalogue product by id or EAN, or a full product definition.
- `aiCoCreatedContent.images`: labels images as AI-made. It covers images only, not text.

**Images.** `POST https://upload.allegro.pl/sale/images`, as binary or as a URL Allegro downloads.
`isAiCoCreated` marks an image as AI-made. At most 16 images per offer.

**Categories and parameters.** `GET /sale/matching-categories?name=` suggests categories for a
phrase (rate limited to 5 requests per second). Category parameters are typed `integer`, `float`,
`string` or `dictionary`, with `required`, `requiredIf` and `displayedIf`. Condition is parameter
`11323` (`11323_1` new, `11323_2` used). This matches the shape SellSnap already fills for OLX.

**Fees.** Listing is free; the commission depends on the category, for example up to 11.5% for
fashion and 2.5–8% for electronics: https://help.allegro.com/fees/pl?marketplaceId=allegro-pl.
The spec has a per-offer fee preview (`/pricing/offer-fee-preview`).

**Other markets.** Offers on allegro.cz, .sk and .hu need a verified company account, Buy Now and a
catalogue product:
https://developer.allegro.pl/tutorials/listing-and-managing-offers-on-foreign-marketplaces-7GndGjeAATn.

**Rate limit.** 9000 requests per minute per client id: https://developer.allegro.pl/about.

## Cost of the build in SellSnap

Nothing in the app is written against a marketplace interface. The photo-to-listing core is
generic: `Advertisement`, `OpenAIClient.analyzeThing` and `polishListing`, photo upload, drafts,
`MyAdvertItem`, `AdvertState`. Everything around it is OLX-typed: accounts (`OlxAccountRecord`,
`OlxCountry`), categories and attributes (`OlxCategory`, `OlxAttribute`), publish
(`PostAdvertRequestMapper`, `OlxLocation`), My Ads, Messages, and the startup gate. 119 of 214 files
under `features/` name OLX. A second marketplace first needs that seam cut, then the Allegro
client, its login, its location model and the shipping and returns set-up.
