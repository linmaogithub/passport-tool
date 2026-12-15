# passport-tool

**ePassport test-card personalization & reader tool**

> 🌐 **English** | [简体中文](README.md)

> 📘 **New here?** Start with the [step-by-step tutorial](docs/en/TUTORIAL.md) — from nothing to a written test card, with 18 figures, including how to buy the right card.

> **v0.1.0-alpha** (2026-11-26) — first public preview; the core personalization flow works. Known issues are listed at the end of this file.

> ⚠️ **FOR TESTING AND EDUCATION ONLY.**
> This tool is intended **only for authorized test cards in a laboratory or development environment**.
> It must not be used to read, copy, clone, or forge any real identity document.
> See [DISCLAIMER.md](DISCLAIMER.md).

[![build](../../actions/workflows/build.yml/badge.svg)](../../actions)
![Java](https://img.shields.io/badge/Java-17-blue)
![License](https://img.shields.io/badge/license-MulanPSL--2.0-blue)

> Most documents under [`docs/`](docs/) are currently written in Chinese (files ending in `.zh-CN.md`).
> This README is the English entry point; the command names and configuration keys it documents are
> identical in both languages.

---

## What this is

It lets you produce a **test card that a standard ePassport reader will accept**, for environments
where you have no specimen passport, or where you cannot put a real document into the card reader:

```
prepare data  →  generate LDS  →  personalise chip  →  read back & verify  →  hand over for integration
```

It covers the ICAO 9303 LDS structure (DG1/2/11/12/15, SOD, EF.COM), supports the 30/90-character
MRZ variants used by Chinese documents, and bundles GlobalPlatformPro for applet installation and
card management.

### Capability boundaries (read this first)

| Capability | Status | Notes |
|---|---|---|
| Read DG1/DG2/DG11/DG12/DG15/SOD/EF.COM | ✅ verified on a third-party reader | 2026-08, by the author; not independently reproduced |
| Write the data groups above | ✅ verified by the author | writing uses the applet's plaintext channel, so it only works with this project's applet |
| BAC (including dynamic MRZ) | ✅ | |
| Chinese MRZ (CS/CD/CT/CR/CF, 30/90 characters) | ✅ | the differentiating feature of this project |
| AA private-key installation | ✅ verified by the author | `aa do` uses SHA-1 + ISO 9796-2; offline vectors, the 2026-11-25 run and the 2026-12-14 re-run on a real card all pass |
| DG3 / DG4 (fingerprint / iris) | ❌ not implemented, not tested | |
| PACE / EAC | ❌ not implemented | the applet side is missing too |
| Passive Authentication (PA) | ❌ intentionally not provided | self-signed certificates, so PA always fails; this is a deliberate trade-off for test cards |
| Real SOD certificate-chain validation | ❌ not provided | would require the ICAO PKI |
| `validate` command | ⚠️ placeholder | parses only; does not verify signatures |
| GUI / installer | ❌ not provided | CLI only |

**Do not** use this tool with real passports, real identity documents, or in any production
issuance pipeline.

---

## Requirements

- Windows 10/11 (the author mainly validates on Windows; Linux/macOS are untested)
- JDK 17+
- A PC/SC card reader (the author uses DESKO and ACS ACR122)
- A JavaCard test card that accepts an applet
- This project's applet (`passportapplet/`, based on the JMRTD reference implementation)

---

## Build

```bash
git clone https://github.com/linmaogithub/passport-tool.git
cd passport-tool

# build only (skip tests)
mvn -B -DskipTests package

# artefacts
# target/passport-tool.jar                      (needs target/lib/gp.jar)
# target/passport-tool-jar-with-dependencies.jar (recommended, single file)
```

Requires Maven 3.9+. The build uses `src/main/resources/tools/gp.jar` (GlobalPlatformPro);
its licence and provenance are documented in [NOTICE](NOTICE).

### Self-contained Windows build (bundled JRE)

Users do not need to install Java. Building it in GitHub Actions is recommended, so it does not
eat up local disk:

- the `windows-package` workflow produces `passport-tool-0.1.0-windows-x64.zip` (app-image + JRE);
- to build it locally or on a second machine, see [docs/PACKAGING.md](docs/PACKAGING.md);
- the result is a folder you unzip and run, not an installer; `.msi` would need WiX and is not
  provided by default.

---

## Quick start (with the built-in sample data)

> The samples are **public test data** and contain no real personal information. Do not replace
> them with real document data and commit the result.

```bash
# 1. create a working directory
mkdir my-testcard && cd my-testcard

# 2. generate the project workspace (release/ + config + a complete sample:
#    DG1/2/11/12/15, EF.COM, SOD, MRZ, portrait)
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar quick-starter

# 3. look at the data (no card reader needed)
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --dg2
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --sod
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --efcom

# 4. the sample already ships test keys and a SOD; to use your own:
java -jar ... keygen --aa
java -jar ... lds gen --dg15
java -jar ... keygen --sod
java -jar ... lds gen --sod      # uses sod_* under release/keys, so the result is reproducible

# 5. before personalizing, put the GP keys into cardKeys in passport-tool.json
#    5a. first use on a blank card: install the applet (do this once)
java -jar ... applet install

#    5b. write the data (this overwrites whatever is on the card — make sure it is a test card)
java -jar ... init --mrz "CSCA32732010<2901178<8108038<2" --all -y
#    from now on, re-personalizing only needs this step; the applet is neither deleted nor reinstalled

# 6. install the AA private key (optional)
java -jar ... aa install

# 7. read back and generate a report
java -jar ... read --all
```

> **Note**: `dg1.bin` and `mrz.txt` in the sample go together.
> If you replace `mrz.txt` with different values you must regenerate `dg1.bin` as well, otherwise
> you get "BAC passes but DG1 still holds the old data".
> `lds gen --dg1` needs a full 88-character TD3 MRZ or a 90-character Chinese MRZ; a 30-character
> BAC-only MRZ is only good for BAC and cannot produce a DG1.

### Using your own data

| File | Content | Command |
|---|---|---|
| `release/mrz.txt` | 30- or 90-character MRZ | write by hand / `mrz --mrz ... --set-project` |
| `release/dg1.bin` | DG1 TLV | `lds gen --dg1` (needs a full 88/90-character MRZ) |
| `release/dg2.jpg` / `.jp2` | portrait | `lds gen --dg2 [--quality 0.8]` |
| `release/dg11.txt` | `PinyinName=...` / `ChineseName=...` | `lds gen --dg11` |
| `release/dg12.bin` | DG12 | sample |
| `release/keys/aa_public.der` | AA public key | `keygen --aa` → `lds gen --dg15` |
| `release/ef.com.bin` | common data | `lds gen --efcom` |
| `release/sod.bin` | security object | `lds gen --sod` |

---

## Command overview

```
passport-tool
├── quick-starter              initialise a project workspace (release/, config, samples)
├── sync                       sync derived files (bac.txt, dg2.jpg, dg_hashes.txt, sync_report.txt)
├── applet install|delete|status  card management: install / delete / query the applet (separate from init)
├── init                       personalise: PUT DATA → BAC → write DGs → install AA (does not install the applet)
├── read                       read a card: --all / --dg1 / --dg2 / ... / --clear
├── write                      write a card: --all / --dg1 / ...
├── validate                   validation (currently a placeholder)
├── lds
│   ├── parse                  parse and display DG1/2/11/12/15/SOD/EF.COM
│   ├── gen                    generate dg1/dg2/dg11/dg15/efcom/sod
│   ├── extract                extract the portrait from DG2
│   └── export                 export AA/SOD key sets
├── keygen --aa | --sod        generate keys / certificates
├── aa install | aa do         install the AA private key / perform AA
├── gp                         pass-through to GlobalPlatformPro
├── mrz                        parse MRZ / BAC
└── hexbin / dumpbin / hash    hex and hash utilities
```

`passport-tool <command> --help` shows the options of each command.

---

## Configuration

The program reads `passport-tool.json` from the **current working directory** (a default config is
created if it does not exist):

```json
{
  "workDir": "./release",
  "cardKeys": {
    "keyEnc": "",
    "keyMac": "",
    "keyDek": ""
  },
  "readerIndex": 0,
  "readerName": "",
  "appletAID": "A0000002471001"
}
```

- `workDir`: data directory (relative to the current directory)
- `readerIndex` / `readerName`: no reader model is built in. When left empty, `quick-starter`
  detects one and `gp` picks its own; with several readers, select one with `readerIndex`
  (`docs/listreaders.txt` may help).
- `cardKeys`: GP keys. The `applet` command (install/delete) and `gp` **require** them and fail
  with an explicit error otherwise (there is no fallback to built-in test keys any more).
  **Do not** put real card keys into the repository or paste them into an issue.
- `appletAID`: the default JMRTD applet AID

> Because the configuration is resolved from the current working directory, run the tool inside a
> dedicated working directory rather than from the repository root.

---

## Project layout

```
src/main/java/com/passport/
├── PassportTool.java            # picocli entry point
├── LdsGenCommand.java            # generate DG / EF.COM / SOD
├── *Command.java                # command layer
├── service/                     # CardService facade and implementation
├── enhanced/                    # APDU constants/dispatch, file system, write options
├── lds/                         # parser / builder / model / mrz / util
├── config/                      # configuration loading
├── gp/                          # GlobalPlatformPro subprocess wrapper
└── util/                        # Hex/Hash/KeyGen etc.
src/main/resources/
├── applet/                      # test applet CAP (built from passportapplet/)
├── keys/                        # sample keys (a public repository must not contain private keys)
├── quickstart/                  # quick-starter templates
└── tools/gp.jar                 # GlobalPlatformPro
passportapplet/                  # applet source (LGPL-2.1+, modified JMRTD reference implementation)
docs/                            # design and validation documents
```

---

## Known issues

Known at the `v0.1.0-alpha` release and on the fix list (details in the
[code review report](docs/CODE-REVIEW.zh-CN.md), in Chinese):

| ID | Issue | Impact | Workaround |
|---|---|---|---|
| C-03 | `CardService.putData()` is an empty implementation | callers believe the MRZ has been initialised | use `init` (sends PUT DATA through GP) |
| C-05 | writing uses a second channel without Secure Messaging | only works with this project's applet; a real card returns `6982` | none (needs a refactor) |
| C-08 | `validate` is a placeholder | it cannot be used as proof of "validation passed" | use `read --all` plus a third-party reader |

Fixed in `v0.1.0-alpha` and covered by tests:

- **C-01**: `lds gen --dg1` now emits a valid DG1 TLV (`61 5B 5F 1F 58 ...`); a 30-character
  BAC-only MRZ is rejected with a clear error
- **C-02**: EF.COM tag mapping moved into `DGType` and the sample `ef.com.bin` regenerated
  (`0x61/0x75/0x6B/0x6C/0x6F/0x77`, without `0x60`)
- **C-04**: AA switched to SHA-1 + ISO 9796-2, with `AaVerifier` extracted so it can be tested offline
- **C-15**: `lds gen --sod` uses the project `keys/`, so the same key produces a reproducible SOD

Further engineering issues (`System.exit`/`printStackTrace`, no logging framework) are in the
review report.

---

## Tests

`mvn verify` runs 10 JUnit 5 cases across 5 test classes:

| Test class | Cases | Coverage |
|---|---|---|
| `Dg1BuilderTest` | 3 | DG1 TLV construction, 30-character BAC-only MRZ rejected, 90-character Chinese MRZ preserved verbatim (then parsed back with JMRTD `DG1File`) |
| `EfcomTest` | 4 | EF.COM generation/parsing round trip, default tag list without `0x60`, directory scan picks up only the DGs actually on the card, `--with-com` puts `0x60` first |
| `AaVerifierTest` | 1 | AA SHA-1 + ISO 9796-2 offline signature vector |
| `SodBuilderTest` | 1 | SOD hashing and determinism |
| `ChinaMrzParserTest` | 1 | parsing a Chinese 30-character MRZ |

`src/test/java` also contains 3 manual debugging classes with only a `main()`
(`TestDG11` / `TestDG12` / `TestDG15SOD`); they have no `@Test` and are not part of the
automated test run.

```bash
mvn -B verify
```

---

## Development & maintenance

- [DEVELOPMENT.md](DEVELOPMENT.md) (Chinese): **AI usage disclosure**, code map, current technical
  debt, rules for future AI assistants
- [docs/UPLOAD-CHECKLIST.md](docs/UPLOAD-CHECKLIST.md) (Chinese): **read before every push**
- [docs/HARDWARE-TEST.md](docs/HARDWARE-TEST.md) (Chinese): **real-card closed-loop testing**,
  produces a log you can share
- [docs/PERF-COMPARISON.zh-CN.md](docs/PERF-COMPARISON.zh-CN.md) (Chinese): **test card vs real card read performance** (conclusion: the remaining cost is card-side crypto)
- `scripts/install-git-hooks.ps1`: install the pre-push check (optional but recommended)

> AI usage disclosure: parts of the code, tests and documentation were drafted with AI assistance;
> the maintainer owns the design, the trade-offs and the testing. Everything is run through
> `mvn verify` before merging, and changes that touch card behaviour require a real-card regression.
> See [DEVELOPMENT.md](DEVELOPMENT.md).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Please read [SECURITY.md](SECURITY.md) before opening an
issue:

- **Do not** paste real documents, real MRZ strings, BAC values, keys, or personal information from
  reader logs into an issue or pull request.
- Reproduce with fictional data (for example `TEST SUBJECT` / `E00000000`).
- **Before pushing**, run `scripts/pre-push-check.ps1`; push only from the official repository, and
  never `git add .` from the old working copy.

---

## License

- main program: **Mulan PSL v2**, see [LICENSE](LICENSE)
- `passportapplet/`: **LGPL-2.1-or-later** (JMRTD reference implementation, original copyright
  headers kept), see `passportapplet/LICENSE`
- third-party components: see [NOTICE](NOTICE)

For the layered licensing, the distribution obligations of the fat jar/CAP and common questions,
see [docs/LICENSING.zh-CN.md](docs/LICENSING.zh-CN.md) (Chinese).
When publishing `jar-with-dependencies` you must also comply with the LGPL/Apache terms of its
dependencies.

---

## Disclaimer

This project is not affiliated with any government, immigration authority, or passport issuing
agency.
"Test card" means a card used only for laboratory validation; it must **not** be used as an
identity document or travel document.
The full statement is in [DISCLAIMER.md](DISCLAIMER.md).
