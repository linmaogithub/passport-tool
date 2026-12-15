# Building the test applet

This directory contains a **modified JMRTD reference applet** used by passport-tool
to create ePassport test cards.

- Upstream: JMRTD `passportapplet` (SoS group, Radboud University)
- License: **LGPL-2.1-or-later** (see the copyright header in each source file).
  The bundled `LICENSE` contains the LGPL-3.0 text, which is one of the versions
  allowed by "or later". Keep the headers when you modify or redistribute.
- Applet AID: `A0000002471001`
- Package: `sos.passportapplet`

See `../docs/LICENSING.zh-CN.md` for the full layered-license explanation and the
obligations when shipping the CAP or the fat jar.

This applet is a **test/research** implementation. It does not implement PACE or
real EAC, and it accepts plain APDUs after BAC (no mandatory Secure Messaging).
Do not use it for anything other than authorized test cards.

## Prerequisites

- JDK 8+ (the applet targets JavaCard 3.0.5; `build.xml` compiles with `-source 1.8`)
- Apache Ant
- Oracle JavaCard SDK (JCDK) 3.0.5, providing `api_classic-3.0.5.jar`
- `lib/ant-javacard.jar` (already in this directory)

## Upstream "evil" test classes

Upstream shipped two research/backdoor classes named `Evil*`. They are **not
registered** as applets and cannot be selected, but they are present in the
source tree and in the currently published CAP. They are kept so that the CAP's
corresponding source is complete under the LGPL.

For a **hardened** build, delete them before compiling:

```bash
rm src/sos/passportapplet/Evil*.java
```

Then confirm the built CAP does not contain them:

```bash
unzip -l build/cap/passportapplet.cap | grep -i evil   # should print nothing
```

If you rebuild without them, update the CAP SHA-256 in
`../docs/APPLET-DIFF.zh-CN.md` and in `../src/main/resources/keys/README.md`.

## Differences from upstream

See `../docs/APPLET-DIFF.zh-CN.md` and the patch files in `patches/`:

- `0001-PassportApplet-aa-put-data.patch` — PUT DATA dispatch + three experimental implementations
- `0002-KeyStore-cref-rsa-init.patch` — RSA key allocation in CREF mode
- `0003-perfectworld-mode-no-ec.patch` — install default crypto mode CREF → PERFECTWORLD,
  and stop allocating EC keys (J3R180 rejects them with `NO_SUCH_ALGORITHM`, install fails
  with 0x6F03; the EAC path that would use them is not implemented here)

## Build

Set `jc.home` in `build.xml` to your JCDK installation, then:

```bash
ant -f build.xml build
```

Output: `build/cap/passportapplet.cap`.

Or use the Makefile if it matches your environment:

```bash
make
```

## Install (for development only)

Use GlobalPlatformPro with **your own** test card keys:

```bash
java -jar gp.jar --key-enc <...> --key-mac <...> --key-dek <...> \
     --install build/cap/passportapplet.cap
```

passport-tool can do this through `passport-tool init`, but it requires
`cardKeys` to be configured in `passport-tool.json`. There are no default keys.

## Verify

```bash
unzip -p build/cap/passportapplet.cap APPLET-INF/applet.xml
```

Expected:

- `<applet-class>sos.passportapplet.PassportApplet</applet-class>`
- `<applet-AID>...A000000247100101</applet-AID>`

## Modifications

This copy differs from upstream JMRTD in (at least) the AA key installation path
and the CREF-mode RSA key initialization. Keep the LGPL headers, state your
changes, and redistribute the corresponding source with any CAP you publish.
