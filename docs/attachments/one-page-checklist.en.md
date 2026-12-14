# passport-tool · one-page checklist

Print this and tick as you go. Every line has an **expected result**; if you do not see it, stop and
check the FAQ in the tutorial (Part 6).

---

## A. Before you buy the card

| ☐ | Check | Expected |
|---|---|---|
| ☐ | Reader works, driver installed | Windows Device Manager lists a smart-card reader |
| ☐ | Seller confirms **JavaCard + GlobalPlatform** | "GP 2.2/2.3" in the answer |
| ☐ | Seller provides **three GP keys** (32 hex each) | three values written down somewhere safe |
| ☐ | Card is **contactless** (or dual-interface) | — |
| ☐ | Card arrives and `gp --info` answers | prints `GP Version` / `JavaCard` |

> Lost or changed keys = dead card. There is no factory reset.

---

## B. Prepare the environment

| ☐ | Step | Command | Expected |
|---|---|---|---|
| ☐ | Unzip | — | a folder containing `passport-tool.exe` |
| ☐ | Open **cmd** (not PowerShell) | `Win + R` → `cmd` | a black console |
| ☐ | Enter the folder | `cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool` | prompt shows that path |
| ☐ | File is there | `dir passport-tool.exe` | the file is listed |
| ☐ | Program runs | `passport-tool.exe --version` | `passport-tool 0.1.0-alpha` + DISCLAIMER |
| ☐ | Create the workspace | `passport-tool.exe quick-starter` | `✅ Quick start completed!` |
| ☐ | Fill in the GP keys | `notepad passport-tool.json` | `cardKeys` has three 32-hex values |

---

## C. Write the card

| ☐ | Step | Command | Expected |
|---|---|---|---|
| ☐ | Is the Applet installed? | `passport-tool.exe applet status` | `Installed : YES` (or `NO` → next line) |
| ☐ | Install once (blank card only) | `passport-tool.exe applet install` | `Applet installed.` |
| ☐ | **Write** | `passport-tool.exe init --mrz "CSCA32732010<2901178<8108038<2" --all -y` | `✅ Init completed successfully!` |
| ☐ | **Read back** | `passport-tool.exe read --all` | ends with `read_report.txt` written |
| ☐ | Look at the report | `notepad release\read_report.txt` | 7 entries: EF.COM, DG1, DG2, DG11, DG12, DG15, SOD |
| ☐ | (optional) AA | `passport-tool.exe aa install` then `aa do` | `Signature: ✅ Valid` |

> 🔴 `init` **erases** the card. Test cards only.
> ⚠️ The quotes around the MRZ are mandatory: cmd treats `<` as redirection.

---

## D. If something goes wrong

| Symptom | First thing to try |
|---|---|
| window flashes and closes | you double-clicked it; use cmd |
| `not recognized as a command` | wrong folder, or you are in PowerShell |
| prompt still on `C:\` | `cd` without `/d` |
| `cannot find the file specified` | MRZ not quoted |
| `GP keys are not configured` | `cardKeys` still empty |
| `applet ... is not installed` | `applet install` |
| `PUT DATA ... rejected` | version mismatch → `applet delete` + `applet install` + `init` |
| `6982` / BAC keeps failing | reseat the card, retry |
| bigger photo will not fit | `applet delete` → `applet install` → `init` (sizes are fixed at creation) |
| DG1 differs from `release\dg1.bin` | you edited `mrz.txt` without `lds gen --dg1` |

Full explanations: tutorial Part 6 (16 questions).
