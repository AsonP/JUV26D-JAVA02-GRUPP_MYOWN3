# NoSQL Sök CLI

En terminalbaserad sök- och dokumenthanteringsapplikation byggd i Java 21 som kombinerar **MongoDB Atlas Local** (permanent dokumentlagring och vektorsökning), **Redis** (sökhistorik, cache och statistik) samt **Ollama** (lokala text-embeddings med `bge-m3`).

---

## Arkitektur och funktioner

* **Dokumenthantering:** Importerar enskilda filer (`.txt`, `.md`) eller hela kataloger, beräknar filhash för dubblettkontroll och sparar dokumenten permanent i MongoDB.
* **Chunking & Embeddings:** Delar upp texter i överlappande textstycken (*chunks*) och genererar vektorrepresentationer lokalt via Ollama (`bge-m3`).
* **Fulltextsökning & Semantisk vektorsökning:** Stödjer både klassisk nyckelordssökning och semantisk sökning med cosinuslikhet via MongoDB Atlas `$vectorSearch`.
* **Redis-cache och historik:** Cachar resultat från vektorsökningar med konfigurerbar livslängd (TTL), loggar sökhistorik och samlar statistik över sökningar samt cache-träffar/missar.
* **Robust fallback:** Applikationen kan startas och användas för lokal in-memory-sökning även om MongoDB, Redis eller Ollama tillfälligt inte är igång.

---

## Förutsättningar

* **Java 21**
* **Maven** (eller medföljande Maven Wrapper `mvnw` / `mvnw.cmd`)
* **Docker & Docker Compose**

---

## Kom igång

### 1. Konfigurera miljövariabler
Kopiera `.env.example` till `.env` i projektets rotkatalog och fyll i önskade uppgifter:

```bash
cp .env.example .env
```

Exempel på innehåll i `.env`:

```env
MONGO_USER=admin
MONGO_PASSWORD=ditt_losenord
MONGO_HOST=localhost
MONGO_PORT=27017
MONGO_DATABASE=nosqlsok

REDIS_HOST=localhost
REDIS_PORT=6379

OLLAMA_URL=http://localhost:11434
EMBEDDING_MODEL=bge-m3

CACHE_TTL_SECONDS=300
CHUNK_MAX_WORDS=150
CHUNK_OVERLAP_WORDS=20
VECTOR_MIN_SCORE=0.55
```

### 2. Starta tjänsterna med Docker
Starta MongoDB Atlas Local, Redis och Ollama i bakgrunden:

```bash
docker compose up -d
```

Ladda ner embedding-modellen `bge-m3` i Ollama-containern (behövs endast första gången):

```bash
docker exec -it nosqlsok-ollama ollama pull bge-m3
```

### 3. Bygg och starta applikationen
Kör applikationen från projektets rotkatalog med Maven:

```bash
# Windows (PowerShell)
.\mvnw.cmd compile exec:java

# macOS / Linux
./mvnw compile exec:java
```
*(Du kan även köra `Main.java` direkt från IntelliJ IDEA.)*

---

## Användning och kommandon

Vid start visas huvudmenyn med tillgängliga kommandon:

### Dokumenthantering

| Kommando | Beskrivning |
| :--- | :--- |
| `import-file <fil>` | Importerar en enskild text- eller markdownfil och skapar embeddings. |
| `import-dir <katalog>` | Importerar samtliga giltiga filer i angiven katalog (t.ex. `import-dir dokument/stader`). |
| `list` | Listar alla inlästa dokument. |

### Sökning

| Kommando | Beskrivning |
| :--- | :--- |
| `search <sökord>` | Utför en skiftlägesokänslig fulltextsökning i dokumentens innehåll. |
| `show <filnamn>` | Visar hela innehållet och teckenantal för ett specifikt dokument. |
| `vector-search <fråga>` | Utför en semantisk vektorsökning via Ollama och MongoDB Atlas. |

### Redis & Statistik

| Kommando | Beskrivning |
| :--- | :--- |
| `history` | Visar de 10 senaste sökningarna lagrade i Redis. |
| `stats` | Visar antal inlästa dokument, totalt antal sökningar samt anslutningsstatus för Redis och MongoDB. |
| `cache-info` | Visar TTL, antal cachade frågor samt cache-träffar och cache-missar i Redis. |

### System

| Kommando | Beskrivning |
| :--- | :--- |
| `help` | Skriver ut kommandomenyn igen. |
| `status` | Kontrollerar och visar aktuell anslutningsstatus mot MongoDB och Redis. |
| `exit` | Stänger databasanslutningar och avslutar programmet. |

---

## Exempel på arbetsflöde

```text
> status
MongoDB: Ansluten
Redis:   Ansluten

> import-dir dokument/stader
[INFO] Importerade 15 dokument.
[INFO] Totalt antal dokument: 15
[INFO] Samtliga dokument sparade i MongoDB.

> vector-search stad vid öken
Fråga:   stad vid öken
Träffar: 3
Dokument: marrakech.txt (chunk #0, likhet: 0.7891)
...

> history
1. [VECTOR] stad vid öken

> cache-info
Redis: Ansluten
TTL (livslängd):     300 sekunder
Cachade sökfrågor:   1
Cache-träffar:       0
Cache-missar:        1
```

---

## Köra tester

Projektet innehåller både enhetstester och integrationstester (JUnit 5). Integrationstesterna mot MongoDB och Redis körs automatiskt när Docker-containrarna är igång och hoppas annars över utan fel.

```bash
# Windows (PowerShell)
.\mvnw.cmd test

# macOS / Linux
./mvnw test
```

---

## Projektstruktur

```text
src/
├── main/java/se/grupp/nosqlsok/
│   ├── Main.java                  # Startpunkt för applikationen
│   ├── cli/
│   │   └── CommandHandler.java    # Meny, kommandotolk och utskrifter
│   ├── config/
│   │   ├── MongoConfig.java       # Anslutning och konfiguration för MongoDB
│   │   └── RedisConfig.java       # Anslutning och poolhantering för Redis
│   ├── model/
│   │   ├── Chunk.java             # Modell för textstycke och embedding-vektor
│   │   ├── Document.java          # Modell för importerat dokument
│   │   └── SearchResult.java      # Modell för träff vid vektorsökning
│   ├── repository/
│   │   ├── MongoRepository.java   # CRUD och \$vectorSearch mot MongoDB
│   │   └── RedisRepository.java   # Historik, cache (TTL) och statistik i Redis
│   ├── service/
│   │   ├── ChunkService.java      # Uppdelning av dokument i överlappande chunks
│   │   ├── EmbeddingService.java  # HTTP-klient mot Ollama för vektor-embeddings
│   │   ├── ImportService.java     # Fil- och kataloginläsning
│   │   └── SearchService.java     # Samordnar sökning, cache och lagring
│   └── util/
│       ├── FileUtil.java          # Hjälpmetoder för filhantering
│       └── HashUtil.java          # SHA-256-hashning av dokument
└── test/java/se/grupp/nosqlsok/   # Enhets- och integrationstester
```
