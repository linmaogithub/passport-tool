# passport-tool step-by-step tutorial

> **Who this is for**: someone who has a test card and a reader and wants to build, from scratch, a
> "ePassport test card that a standard reader will recognise".
> If you can unzip a file and paste a command, you can follow this.
>
> **What you will know afterwards**: what is actually stored inside an ePassport chip, what kind of
> card to buy, and how to write a card yourself.
>
> **Not covered**: real documents, fingerprints/iris (DG3/DG4), PACE/EAC, third-party acceptance
> testing. Each of those gets one line pointing elsewhere.
>
> Version: `0.1.0-alpha` · installer: `passport-tool-0.1.0-windows-x64.zip`
>
> 🌐 **English** | [简体中文](../zh/TUTORIAL.md)

> ⚠️ **Red line**: everything here must be done on an **authorised test card**. `init` erases all
> data on the card. Never insert a real passport or a real ID document.

**Legend**

| Symbol | Meaning |
|---|---|
| ✅ | Seeing this means the step worked |
| ❌ | Seeing this means it failed – check the FAQ |
| 🧩 | Figure (all figures are diagrams or terminal captures; none contain real documents) |
| ⏱ | In a hurry? Read this "5-minute summary" |

---

## Contents

- [Part 1 What an ePassport actually is](#part-1-what-an-epassport-actually-is)
- [Part 2 The card: what to understand before buying](#part-2-the-card-what-to-understand-before-buying)
- [Part 3 How a reader reads it: MRZ, BAC and the jargon](#part-3-how-a-reader-reads-it-mrz-bac-and-the-jargon)
- [Part 4 Writing a card from zero](#part-4-writing-a-card-from-zero)
- [Part 5 What is actually stored: DG1/DG2/DG11 in bytes](#part-5-what-is-actually-stored-dg1dg2dg11-in-bytes)
- [Part 6 Frequently asked questions](#part-6-frequently-asked-questions)
- [Appendix A Command cheat sheet](#appendix-a-command-cheat-sheet)
- [Appendix B passport-tool.json fields](#appendix-b-passport-tooljson-fields)
- [Appendix C Glossary](#appendix-c-glossary)
- [Appendix D Attachments](#appendix-d-attachments)

---

# Part 1 What an ePassport actually is

Many people think an "electronic passport" is just an ordinary passport with a chip glued in, and
that the chip stores a photo and some text. **That is only half right**, and the missing half is
exactly what decides which card you need to buy.

## 1.1 Ordinary passport vs electronic passport

| | Ordinary passport | Electronic passport |
|---|---|---|
| Where the data lives | Ink and photo on paper | Still on paper, **and also stored in a chip** |
| Who can read it | Human eyes, scanners (OCR) | Human eyes + **a reader that sends commands** |
| Can it be edited | No (editing it is forgery) | A test card can be rewritten freely – that is the point |
| Key difference | – | The chip holds not only data but **a program that can execute commands** |

That last row matters: **the chip in an ePassport is not a USB stick. It does not expose file paths
and you cannot "open a folder and look inside".** A reader can only send it commands one at a time,
and the program inside responds with data.

## 1.2 What is inside an ePassport

🧩 **Figure 1-1** The internal structure of an ePassport (left: inside the card; right: outside)

> **Figure 1-1**: an ePassport = a JavaCard runtime inside the chip + one Applet + the data that
> Applet keeps (DG1/DG2/DG11/DG12/EF.COM/SOD). Outside the card sit the reader and the host system,
> talking to the Applet over APDU commands.

![Figure 1-1](../images/tutorial/en/01-epass-structure.png)

Read it as three layers:

**Layer one: the chip is a tiny computer**

This chip is not a memory card. It has a processor, memory, and a **runtime environment** (JavaCard).
Inside JavaCard runs a **small program**, called an **Applet**.

> That is why Part 2 is about buying the right card: **a card without a JavaCard runtime cannot host
> an Applet, and this whole toolchain is useless on it**.

**Layer two: the Applet has a name, and there are two levels**

An Applet is identified by an AID. On our card the measurement shows two levels:

| Level | AID | Meaning |
|---|---|---|
| package | `A0000002471001` | the package that contains the Applet code |
| Applet instance | `A000000247100101` | the instance that actually gets selected and called |

> Many documents blur these and just say "the Applet AID". **Remember: you install a package, you
> call an instance.** This project's default package AID is `A0000002471001`.

**Layer three: the Applet holds data, grouped into DGs**

The data is not one big file; it is grouped by content (Data Group, DG):

| DG | Contents | This project |
|---|---|---|
| DG1 | machine readable zone (MRZ) – the two lines at the bottom of a passport | ✅ used |
| DG2 | face image | ✅ used |
| DG11 | name (pinyin / Chinese) and other personal data | ✅ used |
| DG12 | issuing details (authority, date of issue) | ✅ used |
| EF.COM | a table of contents: which DGs are present | ✅ used |
| SOD | security object: hashes of each DG + a signature | ✅ used |
| DG3/DG4… | fingerprints, iris | ❌ not supported |

The full list of DGs lives in ICAO 9303; there is no need to reproduce it here – you only need to
know which ones this project touches.

## 1.3 How a reader reads it

A reader does not "scan" the chip. It sends **commands** and the chip sends **replies**, back and
forth:

| The reader says | The Applet does |
|---|---|
| `SELECT`: I want to talk to `A000000247100101` | fine, that's me |
| `SELECT`: select the DG1 file | fine |
| `READ BINARY`: give me the contents | here are 95 bytes… |

Two words are enough to remember:

- **APDU**: the standard format of these command/reply pairs. Think of it as "the sentence the
  reader and the card exchange".
- **BAC**: an authentication step that must succeed **before** reading data (it derives keys from
  the MRZ). That is why "you need the MRZ to read the card" – Part 3 explains it.

## 1.4 Where this project sits in that chain

Four things are needed for an ePassport to work:

```
(1) chip + JavaCard (hardware and runtime)   <- decided when you buy the card
(2) the Applet (the program inside the card) <- provided by this project
(3) the data in the card (DG1, DG2, ...)     <- generated and written by this project
(4) reader and host system                   <- yours
```

**This project only does (2) and (3).** It does not build cards, does not build readers, and does not
change the standard.

That explains every precondition later on:

- the card must be able to **host an Applet** (otherwise (2) cannot be installed) → Part 2
- the data must follow the **LDS structure** (otherwise readers cannot parse it) → Parts 3 and 5
- writing must go **through the Applet** (you cannot poke at storage directly) → Part 4

## 1.5 Summary of Part 1

Three sentences:

1. **An ePassport = a chip + a program (Applet) + the data that program manages (DGs)**
2. **An Applet has two AIDs**: package `A0000002471001`, instance `A000000247100101`
3. **A reader does not scan; it sends APDU commands. And reading requires BAC first**

⏱ **5-minute summary**: the chip runs a program, the program manages data, the reader asks for it
with commands.

---

# Part 2 The card: what to understand before buying

This is where **money is most easily wasted** in the whole project.

Start with the conclusion: **blank cards look identical from the outside.** A white card is a white
card – whether it is a JavaCard that can host programs or an access card that stores a few bytes,
you cannot tell them apart on a desk or in a photo.

So this part does not teach you how to look at a card. It covers three things: **what is inside the
card**, **how to tell**, and **what to ask when buying**.

## 2.1 Three kinds of card, identical look, completely different ability

| Type | Common name | What it can do | Usable here? |
|---|---|---|---|
| **Access card** | UID card / M1 card / IC card | stores a serial number + a few KB of blocks; the reader reads blocks | ❌ **not at all** |
| **Memory card** | logic-encrypted card, 4442 | has storage and a simple password, still cannot run programs | ❌ no |
| **JavaCard** | CPU card, GP card | has a JavaCard runtime, **can install and run Applets** | ✅ **only this** |

> All three can be made as white ID-1 plastic cards (85.6 × 54.0 mm), with the same thickness.
> **Appearance, packaging and the seller's words are all unreliable.**

## 2.2 What is inside a JavaCard

🧩 **Figure 2-1** Internal structure of a JavaCard

> **Figure 2-1**: chip → JavaCard runtime (JVM) → one Applet (AID `A000000247100101`, belonging to
> package `A0000002471001`) → the data that Applet manages: DG1/DG2/DG11/DG12/EF.COM/SOD.

![Figure 2-1](../images/tutorial/en/02-card-javacard.png)

The key is the middle layer, the **JVM** (JavaCard runtime). Because it exists, the card can:

- receive and execute APDU commands (Part 1)
- **have new programs installed** – that is what `applet install` does
- maintain structured data inside the program (our DGs)

Without that layer, none of the three is possible.

## 2.3 What is inside an access card

🧩 **Figure 2-2** Internal structure of an access card

> **Figure 2-2**: chip → only a radio-frequency serial number (UID) and some storage blocks.
> **No JVM, no Applet, no way to install anything**; the reader reads and writes blocks directly.

![Figure 2-2](../images/tutorial/en/03-card-access.png)

An access card is essentially "a storage block with a radio". It can do very little: hand back a
fixed string of bytes, or rewrite a few blocks. It does not understand commands, let alone execute
a program.

**That is why it is useless here** – our Applet cannot be installed and there is nowhere to put DGs.

## 2.4 The only reliable test: let the card speak

Since appearance is unreliable, trust only **how the card answers a command**.

One command is enough – the `--info` of GlobalPlatformPro, bundled with this project:

```cmd
passport-tool.exe gp --info
```

🧩 **Figure 2-3** One command, two outcomes

> **Figure 2-3**: left = a real JavaCard, printing `CPLC`, `GP Version`, `JavaCard v3` and more;
> right = an ordinary card, printing `No response` or timing out.

![Figure 2-3](../images/tutorial/en/04-gp-info-compare.png)

**If you can print the following, it is a JavaCard** (excerpt of the real output from the J3R180
used for this tutorial):

```
CPLC: ICFabricator=4790
      ICType=D321
      ICSerialNumber=50029421
Tag 60: 1.2.840.114283.2.2.3
-> GP Version: 2.3
Tag 6: 1.2.840.114283.4.2.85
-> GP SCP02 (i=55)
Tag 66: 1.3.6.1.4.1.42.2.110.1.3
-> JavaCard v3
```

Just look for **`GP Version`** or **`JavaCard`**. If they are there, the card is the right kind.

> 📎 The complete output is the attachment **[`card-info-sample.txt`](../attachments/card-info-sample.txt)** (4 KB). When buying or
> verifying a card, compare it line by line: if your card prints the same lines, it is the same class
> of card; if it doesn't, you bought the wrong thing.

> ⚠️ This command needs "reader + driver + this tool", so you **cannot test a card before you buy
> it**. Two workarounds:
> 1. ask the seller for a screenshot of **`gp --info` output** (sellers have test setups);
> 2. install the environment from Part 4 first, then run the command – verifying **before writing**
>    is the cheapest moment to find out.

## 2.5 Contact vs contactless: this project uses contactless

Electronic passport cards are normally **CPU contactless** cards. This is the second common pitfall.

| | Contact | Contactless |
|---|---|---|
| How it connects | gold **contact pads** touch the reader's pins | near the reader's antenna, over radio waves |
| Standard | ISO/IEC 7816 | ISO/IEC 14443 |
| Frequency | **no RF at all**, electrical contact | **13.56 MHz** (the vast majority) |
| This project | works, but unnecessary | ✅ **this is what we use** |

There is also a **dual-interface card**: it has contact pads on the face *and* an antenna inside, so
both methods work. Your J3R180 is that kind (or purely contactless) – **this project always uses it
contactless**.

🧩 **Figure 2-4** The two faces of one card

> **Figure 2-4**: left is the **gold contact pad** side (the contact interface of a dual-interface
> card); right is the **black magnetic stripe** side (a stripe has nothing to do with the chip – do
> not mistake it for pads).

![Figure 2-4](../images/tutorial/en/15-card-faces.jpg)

**Key point: the frequency has to match.** There are cheap access-control readers on the market that
run at **125 kHz** (reading EM4100 and friends). They cannot read a 13.56 MHz card – **it is not
broken, the frequency is simply different**.

So confirm two things when buying a reader:

1. it supports **PC/SC** (Windows sees it as a smart-card reader)
2. it reads **13.56 MHz, ISO14443 A/B** contactless cards

> Conclusion: **buy a PC/SC reader that can read contactless ID cards**. Put the card on the antenna
> area – no need to line up pads, and no wear from inserting.

🧩 **Figure 2-5** Putting the card on the reader

> **Figure 2-5**: blue box = the card, laid flat; the black body underneath is the reader.
> Contactless reading needs no slot.

![Figure 2-5](../images/tutorial/en/16-card-on-reader.jpg)

## 2.6 TK and GP keys: can the lock be changed?

Every GP card ships with a default set of keys, called the transport key (TK). They are the
"password" for card management (installing and deleting Applets).

Your J3R180 has three of them, one per slot:

```
Version: 255 (0xFF) ID: 1 (0x01) type: DES3  length: 16  (factory key)
Version: 255 (0xFF) ID: 2 (0x02) type: DES3  length: 16  (factory key)
Version: 255 (0xFF) ID: 3 (0x03) type: DES3  length: 16  (factory key)
```

Those three slots map directly to the three values in the config:

| Slot | Purpose | Goes into `passport-tool.json` |
|---|---|---|
| ID 1 | encryption key | `cardKeys.keyEnc` |
| ID 2 | MAC key | `cardKeys.keyMac` |
| ID 3 | data encryption key | `cardKeys.keyDek` |

Three facts matter:

1. **They can be changed**: after receiving the card you may replace the defaults (not covered here).
2. **Once changed, the old value stops working.**
3. **Forget them and the card is scrap**: a GP card has no "factory reset". **If you do not record the
   new keys, the card is locked forever.**

> So always ask the seller: **are these the default keys, or have they been changed? If changed, what
> are the values?** A seller who cannot answer that is not worth buying from.

## 2.7 Buying checklist

Ask these six questions before ordering; if one of them cannot be answered, go elsewhere:

| # | Ask | Good answer |
|---|---|---|
| 1 | Is it a JavaCard / CPU card? | yes, it can host Applets |
| 2 | Does it support GlobalPlatform, and which version? | GP 2.2 or 2.3 |
| 3 | Which secure channel? | SCP02 or SCP03 (this project fills keys the SCP02 way by default) |
| 4 | **Can you give me the GP key values?** | yes (default or already-changed, but they must be provided) |
| 5 | Contactless, or dual-interface? | either; this project reads contactless |
| 6 | Is the capacity enough for an Applet? | an 80 KB-class card like the J3R180 is plenty |

> **One more: you do not need the vendor to initialise anything.** A factory-fresh blank card is
> enough – you install the Applet with `applet install` and write data with `init` yourself.
> Ask the seller **not to touch it**: if they changed the initial keys, you have to chase the new
> values, and if you never get them the card is dead.

## 2.8 Summary of Part 2

Four sentences:

1. **Blank cards are indistinguishable from the outside** – access card, memory card, JavaCard are
   all white plastic
2. **Only a JavaCard can host an Applet**; the other two are useless here
3. **There is exactly one test**: does `gp --info` print `GP Version` / `JavaCard`
4. **Always get the GP keys from the seller**, and remember: **changed keys that are lost mean a
   dead card**

⏱ **5-minute summary**: buy a JavaCard, get the GP keys, use a contactless PC/SC reader – get those
three right and you can order.

---

# Part 3 How a reader reads it: MRZ, BAC and the jargon

Part 1 said a reader must pass **BAC authentication** before it can read data. This part explains
**where the material for BAC comes from**, and untangles the mysterious two lines at the bottom of a
document.

## 3.1 A document has two zones

🧩 **Figure 3-1** Visual zone and machine readable zone

> **Figure 3-1**: the upper part of a passport data page is the **visual zone** (photo, name, dates,
> issuing authority – for humans); the two lines at the bottom are the **MRZ**, for machines.

![Figure 3-1](../images/tutorial/en/05-mrz-areas.jpg)

| | Visual zone | MRZ |
|---|---|---|
| Read by | people (border control, hotel desks) | machines (readers, gates) |
| Format | printed text + photo | fixed-length upper-case letters/digits/`<` |
| Error tolerance | a human can guess | one wrong character invalidates the line |

## 3.2 What MRZ is

The MRZ (machine readable zone) encodes key data at **fixed length**, so a machine does not need
optical character recognition – it just reads by position.

The three most common layouts:

| Layout | Lines × chars | Total | Typically used on |
|---|---|---|---|
| **TD3** | 2 × 44 | **88** | **passports** (the baseline for this tutorial) |
| TD2 | 2 × 36 | 72 | some ID cards |
| TD1 | 3 × 30 | **90** | ID cards, permits (**this project's sample is this one**) |

## 3.3 TD3 field by field (2 lines × 44 chars)

🧩 **Figure 3-2** TD3 annotated

> **Figure 3-2**: each field of the passport test page's MRZ boxed out.

![Figure 3-2](../images/tutorial/en/06-mrz-td3.png)

**Line 1** (44 chars):

| Position | Contents |
|---|---|
| 1–2 | document type, `P` for passports |
| 3–5 | issuing state, `CHN` for China |
| 6–44 | name: `surname<<given`, padded with `<` |

**Line 2** (44 chars):

| Position | Contents |
|---|---|
| 1–9 | document number |
| 10 | document number check digit |
| 11–13 | nationality |
| 14–19 | date of birth `YYMMDD` |
| 20 | birth date check digit |
| 21 | sex (`M`/`F`/`<`) |
| 22–27 | date of expiry `YYMMDD` |
| 28 | expiry check digit |
| 29–42 | personal number (may be empty) |
| 43 | personal number check digit |
| 44 | **composite check digit** (computed over the earlier parts) |

## 3.4 Check digits: one digit, designed to catch typos

No formulas here – just an example. The single digits in line 2 are computed from the field before
them:

| Field | Actual value (first n chars) | Last char = check digit |
|---|---|---|
| document number | `CA3273201` | `0` |
| date of birth | `810803` | `8` |
| date of expiry | `290117` | `8` |

So the document number appears in the MRZ as `CA3273201` + `0`. The reader **recomputes** it; if it
does not match, the line is dirty or was mistyped.

> In this project's sample string `CSCA32732010<2901178<8108038<2`, the `0` / `8` / `8` are exactly
> those three check digits.

## 3.5 The standard case: the MRZ *is* DG1

In a standard electronic passport, **the content of DG1 is this MRZ** (88 chars, wrapped in a TLV
tag). That is why documentation often says "the MRZ inside DG1".

## 3.6 The exception: different length, and BAC uses only part of it

This project's sample card (a Hong Kong/Macao permit) uses the **TD1-style 90 characters**
(3 lines × 30), not 88.

More importantly: **BAC uses only three fields inside the first 30-character line.** Here is how
those 30 characters are actually split (taken from this project's parser):

| Position | Contents | Sample value |
|---|---|---|
| 0–1 | document type | `CS` |
| 2–10 | document number | `CA3273201` |
| 11 | document number check digit | `0` |
| 12 | separator | `<` |
| 13–18 | date of expiry | `290117` |
| 19 | expiry check digit | `8` |
| 20 | separator | `<` |
| 21–26 | date of birth | `810803` |
| 27 | birth check digit | `8` |
| 28 | separator | `<` |
| 29 | 30th character (not parsed by this tool) | `2` |

> What is that 30th character? This project's parser **does not use it**, and this tutorial does not
> guess – it affects neither writing nor reading.

🧩 **Figure 3-3** 88 characters vs 90 characters

> **Figure 3-3**: top is the passport TD3 (2×44), bottom is the permit (3×30), with the first
> 30-character line highlighted.

![Figure 3-3](../images/tutorial/en/07-mrz-30-vs-90.png)

🧩 **Figure 3-4** What the permit actually looks like

> **Figure 3-4**: a Hong Kong/Macao permit (sample), **85.6 × 54.0 mm**. The red box is the 30
> characters in question.

![Figure 3-4](../images/tutorial/en/17-permit-30char.jpg)

**This corollary matters**: because BAC recognises only those three fields, when you change data you
**must change `release\mrz.txt` and `release\dg1.bin` together**. Change only one and you get the
strange situation where "BAC passes but DG1 still holds the old content".

## 3.7 BAC: exchanging a password before reading

BAC stands for Basic Access Control. In one sentence: **it proves you actually know the document's
details**, otherwise the chip refuses to be read.

It uses only three seeds:

| Seed | From |
|---|---|
| **document number** | MRZ |
| **date of birth** | MRZ |
| **date of expiry** | MRZ |

The reader derives keys from those three fields, compares them with the card, and only proceeds on a
match.

> That is why "without the MRZ you cannot read the card" – the design exists so that **someone who
> finds your passport cannot read the chip**. As the owner of a test card, you have the MRZ.

The `--mrz` argument of `init` is exactly how you hand **those three fields** over.

## 3.8 DG overview: this project uses only four data groups

| DG | Contents | This project | How to look |
|---|---|---|---|
| **DG1** | MRZ | ✅ | byte-by-byte in Part 5 |
| **DG2** | face image | ✅ | Part 5 |
| **DG11** | name and other personal data | ✅ | Part 5 |
| **DG12** | issuing details | ✅ | `lds parse --dg12` |
| DG3/DG4 | fingerprints, iris | ❌ not supported | – |
| DG5–DG10, DG13–DG16 | others (signatures, image variants) | unused | see the [official ICAO Doc 9303 page](https://www.icao.int/Security/FAL/TRIP) |

Two more things are not DGs but you must know them:

| | Purpose |
|---|---|
| **EF.COM** | the card's table of contents: declares which DGs exist |
| **SOD** | hashes of each DG + a signature, used for Passive Authentication (self-signed here, so PA is expected to fail) |

## 3.9 Summary of Part 3

1. **The MRZ is a fixed-length string for machines**: standard passports use TD3 (2×44=88), permits often TD1 (3×30=90)
2. **The last digit of each field is a check digit**: for document number `CA3273201` it is `0`
3. **In the standard case the MRZ is DG1**; this project's BAC uses only **document number / birth date / expiry date** from the first 30 characters
4. **BAC exchanges those three seeds**; no match, no reading

⏱ **5-minute summary**: the MRZ is the machine-readable lines at the bottom; BAC uses three fields
from it as a password; DG1 stores the text itself.

## 3.10 How to "fake" a document for testing: a printout plus a blank card

A standard passport data page is **125 × 88 mm**, a size larger than an ID-1 card (**85.6 × 54.0
mm**). But **you do not need to produce an actual booklet** – a printout plus a blank card is enough:

| Element | What simulates it |
|---|---|
| visual zone (photo, text) | the test page printed at its real size |
| MRZ | the same printout, at the bottom |
| chip data | a blank JavaCard (the real data lives in the chip) |

How to do it:

1. print the test page at its real size
   - passport TD3 example → **125 × 88 mm** (attachment [`passport-sample-print.png`](../attachments/passport-sample-print.png))
   - permit (ID-1) → **85.6 × 54.0 mm** (attachment [`permit-sample-print.png`](../attachments/permit-sample-print.png))
2. put the printout next to the reader, or into a card sleeve, as "the visible side"
3. put the blank card on the reader, as "the chip side"

🧩 **Figure 3-5** Printout + blank card

> **Figure 3-5**: the upper part is the **blank card** (chip data lives in it), the lower part is the
> **printed test page** (visual-zone material). Together they are "one document".

![Figure 3-5](../images/tutorial/en/18-print-plus-card.jpg)

That way you never build a booklet, and you never touch a real document.

> Size tip: an ID-1 printout fits into common card sleeves; a passport-page printout is best laid flat
> next to the reader's scan window.

---

# Part 4 Writing a card from zero

By now the card is bought and the concepts are clear. This part is all **copy-and-paste commands**;
when you are done, the card is written.

> This part assumes you have downloaded `passport-tool-0.1.0-windows-x64.zip` and unzipped it.

## 4.1 Check your starting point

| Starting point | Sign | What to do |
|---|---|---|
| **A. brand-new blank card** | this project's Applet was never installed | `applet install` first, then `init` |
| **B. written before** | the Applet is already on the card | just `init`, **no reinstall** |

If you are not sure, `applet status` in step 4.6 will tell you.

## 4.2 Open cmd and enter the program directory

Press `Win + R`, type `cmd`, press Enter. Then type:

```cmd
cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool
```

Three notes:

- `/d` is **required** – in cmd, changing drive letter (C: → D:) fails without it
- the path depends on where you unzipped; the test is simple: **after this command, `dir` must list
  `passport-tool.exe`**
- if your unzip tool did not create the `passport-tool-0.1.0-windows-x64` level, drop it and run
  `cd /d d:\passport-tool`

Verify:

```cmd
dir passport-tool.exe
```

✅ it should list the file.

## 4.3 First command: does it run?

```cmd
passport-tool.exe --version
```

🧩 **Figure 4-1** Version and disclaimer

> **Figure 4-1**: the terminal prints the version, the copyright and a long `DISCLAIMER`
> (FOR TESTING AND EDUCATION ONLY).

![Figure 4-1](../images/tutorial/en/08-version.png)

✅ Seeing `passport-tool 0.1.0-alpha` means the program is fine. That disclaimer is **printed on
purpose every time** – a reminder that this only belongs on test cards.

> 💡 In cmd you do **not** need `.\` (that is a PowerShell rule). Type it exactly as shown.

## 4.4 Generate the workspace

```cmd
passport-tool.exe quick-starter
```

🧩 **Figure 4-2** quick-starter output

> **Figure 4-2**: the terminal prints `Keys copied: 5 files` / `✅ Quick start completed!` and shows
> the detected reader.

![Figure 4-2](../images/tutorial/en/09-quickstarter.png)

✅ It creates:

| Output | What it is |
|---|---|
| `passport-tool.json` | configuration (you edit it next) |
| `release\` | 10 files: one complete set of public test data |
| `release\keys\` | 5 public test keys |

## 4.5 Fill in the GP keys

```cmd
notepad passport-tool.json
```

Find `cardKeys` and replace the three empty strings with **your card's keys**:

```json
{
  "workDir": "./release",
  "cardKeys": {
    "keyEnc": "your-key-1",
    "keyMac": "your-key-2",
    "keyDek": "your-key-3"
  },
  "readerIndex": 0,
  "readerName": "",
  "appletAID": "A0000002471001"
}
```

Rules:

- each value is **32 hex characters** (= 16 bytes), no spaces, no `0x`
- the three values may be the same or different, **whatever the seller gave you**
- save, then close Notepad

🧩 **Figure 4-3** Filling cardKeys in Notepad

> **Figure 4-3**: the three fields filled in (values masked).

![Figure 4-3](../images/tutorial/en/10-cardkeys.png)

> ⚠️ A wrong value here does not affect viewing data, but the next Applet operation will fail
> immediately with `GP keys are not configured` or an authentication error.

## 4.6 Check whether the Applet is installed

```cmd
passport-tool.exe applet status
```

🧩 **Figure 4-4** Two outcomes

> **Figure 4-4**: `Installed : YES` (skip to 4.7) or `Installed : NO` (install first).

![Figure 4-4](../images/tutorial/en/11-applet-status.png)

If it says `NO`, install it once (**only needed once on a blank card**):

```cmd
passport-tool.exe applet install
```

✅ `Applet installed.` means success.

## 4.7 Write the data (personalisation)

> 🔴 **This erases existing data on the card. Make sure it is a test card.**

```cmd
passport-tool.exe init --mrz "CSCA32732010<2901178<8108038<2" --all -y
```

What the three arguments mean:

| Argument | Meaning |
|---|---|
| `--mrz "..."` | derive BAC's three seeds from this MRZ string (Part 3) |
| `--all` | write every DG in `release\` |
| `-y` | skip the "are you sure" prompt |

> ⚠️ **Keep the double quotes.** The MRZ contains `<`, which cmd treats as redirection – without
> quotes you get `The system cannot find the file specified.` (verified in cmd)

🧩 **Figure 4-5** The init run

> **Figure 4-5**: `PUT DATA completed.` → `BAC successful!` → per-file `Loaded: dg1.bin (95 bytes)`
> → `All DGs written successfully.` → `✅ Init completed successfully!`

![Figure 4-5](../images/tutorial/en/12-init.png)

✅ `✅ Init completed successfully!` means the card is written.

> 💡 **Writing again later**: just re-run the same command. **No need to delete the Applet, no extra
> flags.**

## 4.8 Read it back

```cmd
passport-tool.exe read --all
```

🧩 **Figure 4-6** The read --all result

> **Figure 4-6**: the read process, ending with `read_report.txt` being generated.

![Figure 4-6](../images/tutorial/en/13-readall.png)

The result is not printed to the screen; it is written to files:

```cmd
notepad release\read_report.txt
```

✅ the report lists seven entries: EF.COM, DG1, DG2, DG11, DG12, DG15, SOD.

## 4.9 Optional: install the AA private key and verify

```cmd
passport-tool.exe aa install
```

```cmd
passport-tool.exe aa do
```

✅ `Signature:  ✅ Valid` means the card can sign a challenge with its own private key.

> ⚠️ If you used `init --force` earlier (it reinstalls the Applet), the AA private key on the card is
> wiped and you **must run `aa install` again**.

## 4.10 ✅ Full checklist

| Check | Expected |
|---|---|
| `passport-tool.exe --version` | prints the version |
| files in `release\` | 10 data files + 5 keys under `keys\` |
| `applet status` | `Installed : YES` |
| last line of `init` | `✅ Init completed successfully!` |
| `read_report.txt` | 7 DGs listed |
| `aa do` (optional) | `✅ Valid` |

Six ticks and the card is done.

---

> Next part: what those `.bin` files actually look like, and how to decode them into readable data.

---

# Part 5 What is actually stored: DG1/DG2/DG11 in bytes

We have said "write the DGs to the card" all along; this part opens the three `.bin` files in
`release\` and shows you what is inside.

Remember one sentence first: **every DG is TLV** – `Tag` (what this is) + `Length` (how long) +
`Value` (the content). Once you see that layer, you can read any DG yourself.

## 5.1 First the table of contents: EF.COM

```cmd
passport-tool.exe dumpbin release\ef.com.bin
```

Only 26 bytes:

```
60 18                      | 60 = EF.COM itself, 18 = length 24
   5F 01 04 30 31 30 37    | 5F01 = LDS version, len 4, ASCII "0107" -> LDS 1.7
   5F 36 06 30 34 30 30 30 30   | 5F36 = Unicode version, "040000" -> 4.0.0
   5C 06 61 75 6B 6C 6F 77 | 5C = tag list, 6 tags: 61 75 6B 6C 6F 77
```

Those last six bytes are the "table of contents":

| Tag | Meaning |
|---|---|
| `61` | DG1 (MRZ) |
| `75` | DG2 (face) |
| `6B` | DG11 (name etc.) |
| `6C` | DG12 (issuing details) |
| `6F` | DG15 (AA public key) |
| `77` | SOD |

> So you never have to guess "what is on this card" – EF.COM says it. Readers also read it first and
> then decide which DGs to fetch.

## 5.2 DG1: three nested layers, and the MRZ inside

```cmd
passport-tool.exe dumpbin release\dg1.bin
```

First lines of the output:

```
File size: 95 bytes

00000000: 61 5D 5F 1F 5A 43 53 43 41 33 32 37 33 32 30 31  a]_.ZCSCA3273201
00000010: 30 3C 32 39 30 31 31 37 38 3C 38 31 30 38 30 33  0<2901178<810803
00000020: 38 3C 32 4C 4C 4D 47 4C 4A 50 4B 4D 48 4F 4D 5A  8<2LLMGLJPKMHOMZ
```

The ASCII column on the right already gives it away. Byte by byte:

| Bytes | Meaning |
|---|---|
| `61` | DG1 tag |
| `5D` | length **93** (everything after) |
| `5F 1F` | MRZ tag (two-byte tag) |
| `5A` | MRZ content length **90** |
| `43 53 43 41 …` | 90 ASCII characters – the MRZ |

Do the arithmetic: `1 + 1 + 2 + 1 + 90 = 95` bytes, matching the file size ✅

Take the 90 characters after `5A` and you get:

```
CSCA32732010<2901178<8108038<2LLMGLJPKMHOMZHENGJIAN<<YANGBENFABB161111<<<...
```

Its **first 30 characters** (`CSCA32732010<2901178<8108038<2`) are exactly what is in
`release\mrz.txt`, and they are the line BAC uses – which is the "MRZ = DG1" point from Part 3, plus
"BAC only takes three fields from it".

To decode it into text, use the MRZ command:

```cmd
passport-tool.exe mrz --mrz "CSCA32732010<2901178<8108038<2"
```

```
Document Number: CA3273201
Birth Date:      810803
Expiry Date:     290117
```

🧩 **Figure 5-1** The three layers of DG1

> **Figure 5-1**: `61` → `5D` → `5F1F` → `5A` → 90 characters, highlighted layer by layer.

![Figure 5-1](../images/tutorial/en/14-dg1-tlv.png)

## 5.3 DG2: not "a JPG", but "a face record + a JPEG"

This is the easiest one to misunderstand. Many people assume DG2 is simply an image file; in fact it
is wrapped three times:

```
75 82 0F 7A           | 75 = DG2 itself, length 3962
   7F 61 82 0F 75     | 7F61 = biometric information group, length 3961
      02 01 01         | number of groups = 1
      7F 60 82 0F 6D   | 7F60 = biometric information, length 3949
         A1 0E         | A1 = header template, length 14 (declares the format)
            81 01 02   |
            82 01 00   |
            87 02 01 01|
            88 02 00 08|
         5F 2E 82 0F 58| 5F2E = data block, length 3928
            46 41 43 00 30 31 30 …   <- 46-byte ISO 19794-5 face record header ("FAC" + version "010")
            FF D8 FF E0 00 10 4A 46 49 46 …  <- here the JPEG (JFIF) starts
```

Two takeaways:

1. **The image data block `5F 2E` starts with a 46-byte record header**; the real JPEG begins at byte
   47 (`FF D8 FF`, followed by `JFIF`).
2. So **renaming DG2's data to `.jpg` will not open** – you must strip the TLV and the outer record
   header first.

The tool does that for you:

```cmd
passport-tool.exe lds parse --dg2
```

```
=== DG2 Parse ===
File: .\release\dg2.bin
Size: 3966 bytes
Image Format: JPEG (detected)
Width:  270 pixels
Height: 352 pixels
Image Data Size: 3882 bytes
```

Export the photo:

```cmd
passport-tool.exe lds extract --dg2
```

```
Output: .\release\dg2.jpg
Image size: 270x352, 3882 bytes
```

✅ `release\dg2.jpg` is the face stored in the card. Double-click it to confirm.

> The numbers add up: data block 3928 bytes − 46-byte header = **3882 bytes**, exactly the exported
> JPEG.

## 5.4 DG11: the name is stored twice, in Chinese and pinyin

`release\dg11.bin` is only 44 bytes, the smallest of the set:

```
6B 2A                      | 6B = DG11 itself, length 42
   5C 04 5F 0E 5F 0F      | 5C = tag list: 5F0E (name), 5F0F (other names)
   5F 0E 0C               | 5F0E = name, length 12
      E8 AF 81 E4 BB B6 E6 A0 B7 E6 9C AC   <- UTF-8: "证件样本" (4 chars × 3 bytes)
   5F 0F 12               | 5F0F = other names, length 18
      5A 48 45 4E 47 4A 49 41 4E 3C 3C 59 41 4E 47 42 45 4E  <- ASCII: "ZHENGJIAN<<YANGBEN"
```

With the tool:

```cmd
passport-tool.exe lds parse --dg11
```

```
=== DG11 Parse ===
File: .\release\dg11.bin
Size: 44 bytes

Pinyin Name:  ZHENGJIAN<<YANGBEN
Chinese Name: 证件样本
```

Note: **the Chinese name is UTF-8** (`E8 AF 81` is the character 证), so four characters take 12
bytes; the pinyin is plain ASCII, and `<<` separates surname from given name (same convention as the
MRZ in Part 3).

## 5.5 SOD: hashes and a signature

SOD holds no personal data; it carries "a fingerprint of every DG plus a signature".

```cmd
passport-tool.exe lds parse --sod
```

```
=== SOD Parse ===
File: .\release\sod.bin
Size: 1666 bytes

Digest Algorithm:   SHA-256
Signature Algorithm: RSA

Certificate:
  Subject:  C=XX, O=Not a real authority, OU=Test Card,
            CN=TEST ONLY - Passport Test CA 001
  ...

Data Group Hashes (5 entries):
  0x01: 32 bytes
  0x02: 32 bytes
  0x0B: 32 bytes
  0x0C: 32 bytes
  0x0F: 32 bytes
```

Two observations:

1. The certificate subject says **`TEST ONLY`** and `Not a real authority` on purpose – this project
   **deliberately** avoids any real institution's name.
2. Because the certificate is self-signed, **Passive Authentication will always fail**. That is a
   design trade-off, not a bug: a test card should not pretend to pass PA.

## 5.6 Summary of Part 5

| File | Size | Structural point | How to look |
|---|---|---|---|
| `dg1.bin` | 95 B | `61` → `5D` → `5F1F` → `5A` → 90-char MRZ | `dumpbin` / `mrz` |
| `dg2.bin` | 3966 B | three TLV layers + 46-byte header + JPEG (270×352) | `lds parse --dg2` / `lds extract --dg2` |
| `dg11.bin` | 44 B | `5F0E` Chinese (UTF-8) + `5F0F` pinyin (ASCII) | `lds parse --dg11` |
| `ef.com.bin` | 26 B | six tags after `5C` = the table of contents | `lds parse --efcom` |
| `sod.bin` | 1666 B | five DG hashes + a self-signed certificate | `lds parse --sod` |

⏱ **5-minute summary**: every DG is `Tag + Length + Value`; DG1 holds the MRZ, DG2 holds "record
header + JPEG", DG11 holds the Chinese name and the pinyin.

---

# Part 6 Frequently asked questions

Ordered as "symptom → cause → what to do". Search this page (`Ctrl + F`) with the error text.

## The program will not start

**1. Double-clicking `passport-tool.exe` flashes a window and it closes**
→ it is a command-line program, there is no GUI.
→ open `cmd`, `cd` to the program directory, run it there.

**2. `'passport-tool.exe' is not recognized as an internal or external command`**
→ you are not in the program directory (or the name is wrong).
→ `dir passport-tool.exe` to confirm the file is there; if not, `cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool` again.

**3. After `cd`, the prompt still shows `C:\Users\...`**
→ you changed drive letter without `/d`.
→ use `cd /d d:\...`.

**4. `The term 'passport-tool.exe' is not recognized as a cmdlet…`**
→ you are in **PowerShell**, not cmd.
→ either switch to cmd, or write `.\passport-tool.exe` in PowerShell.

## Arguments and configuration

**5. `The system cannot find the file specified.` (although the files are there)**
→ the `<` in the MRZ was taken as a redirection operator – you dropped the quotes.
→ write `--mrz "CSCA32732010<2901178<8108038<2"`; the quotes are mandatory.

**6. `GP keys are not configured…`**
→ `cardKeys` in `passport-tool.json` is still empty (deliberately; the tool ships no default keys).
→ fill the three 32-hex values as in step 4.5.

**7. `AA private key not found: .\release\keys\aa_private.der`**
→ the AA private key file is missing; `quick-starter` normally puts it there.
→ restore it with `passport-tool.exe lds export --aa`

## Reader and card

**8. `No smart card reader found`**
→ the reader is not recognised by Windows.
→ check, in order: plugged in → driver installed → not held by another program (banking tools, the
reader's own utility).

**9. `applet A0000002471001 is not installed on this card`**
→ this project's Applet is not on the card yet.
→ `passport-tool.exe applet install` (once on a blank card).

**10. `Error: PUT DATA (MRZ initialization) was rejected by the applet`**
→ the Applet on the card is an older version that does not match the client.
→ `applet delete` → `applet install` → `init` again.

**11. `GET CHALLENGE` returns `6982` / BAC keeps failing**
→ a known issue of older versions: the authentication state stayed in the card between commands.
→ current versions power-cycle the card before and after every command; if it still happens, reseat
the card and retry.

**12. Writing a larger face image fails**
→ the file size on the card is fixed **when the file is first created**.
→ `applet delete` → `applet install` → `init` again, so it reallocates with the new size.

**13. `aa do` prints `❌ Invalid`, or a third-party tool reports AA `Suspicious`**
→ either the AA private key is not installed, or the DG15 public key on the card does not match your
private key.
→ redo: `keygen --aa` → `lds gen --dg15` → `init --all` → `aa install`.

## Data and configuration

**14. After switching directories the program cannot find my data**
→ configuration is resolved **from the current directory**: wherever `passport-tool.json` is,
`release\` is relative to that.
→ stay in one directory; do not hop around.

**15. The DG1 read back differs from `release\dg1.bin` / BAC passes but content is wrong**
→ you changed `mrz.txt` without regenerating `dg1.bin` (or the other way round).
→ change both: after editing `mrz.txt`, run `lds gen --dg1`.

**16. How do I do acceptance testing with a third-party reader?**
→ not covered here (to keep the document small).
→ the repository has scripts: `scripts\probe.ps1` (19 assertions) and `scripts\hw-regression.ps1`
(one-command regression), documented in `docs\HARDWARE-TEST.md`. **Note: the Windows zip does not
contain these scripts – take them from the repository.**

---

# Appendix A Command cheat sheet

| Goal | Command |
|---|---|
| version (with disclaimer) | `passport-tool.exe --version` |
| help | `passport-tool.exe --help` |
| create the workspace | `passport-tool.exe quick-starter` |
| show the EF.COM index | `passport-tool.exe lds parse --efcom` |
| hex dump DG1 | `passport-tool.exe dumpbin release\dg1.bin` |
| decode an MRZ string | `passport-tool.exe mrz --mrz "<MRZ>"` |
| show DG2 image info | `passport-tool.exe lds parse --dg2` |
| export the DG2 face | `passport-tool.exe lds extract --dg2` |
| show DG11 names | `passport-tool.exe lds parse --dg11` |
| show DG12 issuing details | `passport-tool.exe lds parse --dg12` |
| show SOD | `passport-tool.exe lds parse --sod` |
| is the Applet installed | `passport-tool.exe applet status` |
| install the Applet | `passport-tool.exe applet install` |
| delete the Applet | `passport-tool.exe applet delete` |
| **write the card** | `passport-tool.exe init --mrz "<MRZ>" --all -y` |
| **read the card** | `passport-tool.exe read --all` |
| install the AA private key | `passport-tool.exe aa install` |
| verify AA | `passport-tool.exe aa do` |
| export test keys | `passport-tool.exe lds export --aa` / `--sod` |
| card GP information | `passport-tool.exe gp --info` |

> `hash` / `hexbin` / `dumpbin` / `validate` do not currently support `--help`; see the table above
> for their usage.

---

# Appendix B `passport-tool.json` fields

| Field | Meaning | When to change |
|---|---|---|
| `workDir` | data directory, relative to the current directory | when you want data elsewhere |
| `cardKeys.keyEnc` | GP key 1, 32 hex chars | **mandatory** before writing / installing |
| `cardKeys.keyMac` | GP key 2 | same |
| `cardKeys.keyDek` | GP key 3 | same |
| `readerIndex` | which reader to use, 0-based | when several readers are attached |
| `readerName` | reader name (may be empty) | usually leave alone |
| `appletAID` | Applet package AID, default `A0000002471001` | only if you changed the Applet |

---

# Appendix C Glossary

| Term | One-line explanation |
|---|---|
| **ePassport** | an electronic passport with a chip |
| **JavaCard** | a smart-card platform that can install and run small programs |
| **Applet** | the small program running inside a JavaCard |
| **AID** | application identifier; here: package `A0000002471001`, instance `A000000247100101` |
| **APDU** | the command/reply format between reader and card |
| **LDS** | the overall structure of ePassport data (DGs + EF.COM + SOD) |
| **DG** | data group; a file per content type (DG1=MRZ, DG2=face, …) |
| **EF.COM** | the card's table of contents |
| **SOD** | security object: per-DG hashes + a signature |
| **MRZ** | machine readable zone, the fixed-length lines at the bottom of a document |
| **TD1 / TD2 / TD3** | the three MRZ layouts (3×30 / 2×36 / 2×44) |
| **check digit** | the single digit at the end of an MRZ field, for error detection |
| **BAC** | pre-read authentication, seeded by document number / birth date / expiry date |
| **AA** | Active Authentication: the card signs a challenge with its private key |
| **PA** | Passive Authentication: validates the SOD chain; self-signed here, **expected to fail** |
| **GP (GlobalPlatform)** | the card management standard used to install/delete Applets |
| **SCP02** | one GP secure-channel protocol (the card measured here supports i=55) |
| **CPLC** | card fabrication data (IC type, serial number, dates) |
| **TK** | Transport Key, the factory-default GP keys |
| **UID** | the radio serial number of a contactless card; **unrelated to running programs** |
| **PC/SC** | the standard smart-card reader interface on Windows |

---

# Appendix D Attachments

All five, in the order you will need them:

| # | File | Purpose |
|---|---|---|
| 1 | [`permit-sample-print.png`](../attachments/permit-sample-print.png) | permit test page, print at **85.6 × 54.0 mm**; matches this tutorial's sample data exactly |
| 2 | [`passport-sample-print.png`](../attachments/passport-sample-print.png) | Chinese passport test page (TD3 example), print at **125 × 88 mm**; for the TD3 walkthrough in Part 3 |
| 3 | [`card-info-sample.txt`](../attachments/card-info-sample.txt) | **real `gp --info -v` output from a J3R180** (redacted). When buying or verifying a card, run the same command and compare: `GP Version` / `JavaCard` must be there |
| 4 | [`passport-tool.template.json`](../attachments/passport-tool.template.json) | commented config template: `_`-prefixed keys are ignored by the tool, so keep or delete them freely |
| 5 | [`one-page-checklist.en.md`](../attachments/one-page-checklist.en.md) | one-page checklist: buying / setup / writing / troubleshooting, printable |

> Both test pages are **synthetic samples** (the document itself says "specimen"), with no real
> personal data.
> The GP keys in [`card-info-sample.txt`](../attachments/card-info-sample.txt) are masked as `<REDACTED-32HEX>`; **your own output will not
> be masked, so delete those lines before posting it anywhere.**

---

> That is the end. If this document disagrees with the actual program, trust the `--help` output and
> the repository's `docs\VALIDATION.md`, and please open an issue.
