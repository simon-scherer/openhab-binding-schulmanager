# openHAB Schulmanager Online Binding

Unofficial [openHAB](https://www.openhab.org) binding for [Schulmanager Online](https://www.schulmanager-online.de), the school platform used by many schools in Germany.
Timetable with substitutions, exams, school events, homework and parent letters (Elternbriefe) of each child, plus Main UI widgets for one page per child.

![Page with timetable, exams, school events and parent letters](bundles/org.openhab.binding.schulmanager/doc/page-desktop-dark.png)

**[Documentation of the binding](bundles/org.openhab.binding.schulmanager/README.md)**

> Not affiliated with or supported by Schulmanager Online GmbH.
> Schulmanager Online has no public API; the binding uses the same interface as the Schulmanager web application, which may change at any time.

## Installation

The version of the binding depends on your openHAB version, because openHAB 5.3 replaced Jetty 9 with Jetty 12:

| openHAB       | Binding                                                                                                |
|---------------|--------------------------------------------------------------------------------------------------------|
| 5.3 or newer  | 3.x, [latest release](https://github.com/simon-scherer/openhab-binding-schulmanager/releases/latest)   |
| 5.0 to 5.2    | [2.0.0](https://github.com/simon-scherer/openhab-binding-schulmanager/releases/tag/v2.0.0)             |

1. Download `org.openhab.binding.schulmanager-<version>.jar` in the version for your openHAB from the table above.
1. Copy it into the `addons` folder of your openHAB installation (e.g. `/usr/share/openhab/addons`).
1. Create the account bridge, either in the UI (Settings → Things → + → Schulmanager Online Binding) or with a `.things` file, see [examples/conf/things](examples/conf/things/schulmanager.things).
1. When the bridge is online, its property `students` lists the IDs of your children. Add one `student` thing per child.
1. Optional: copy the widgets and the page from [examples/conf/yaml](examples/conf/yaml) to `$OPENHAB_CONF/yaml` and the items from [examples/conf/items](examples/conf/items) to `$OPENHAB_CONF/items`.

## Versioning

The binding has its own version number (e.g. 1.0.0), independent of the openHAB version: the third digit for fixes, the
second for new features. Each release states the openHAB version it was built for. When replacing the JAR, remove
the old `org.openhab.binding.schulmanager-*.jar` from the `addons` folder first, otherwise openHAB may load both versions.

## Repository Layout

| Path                                       | Content                                                                    |
|--------------------------------------------|----------------------------------------------------------------------------|
| `bundles/org.openhab.binding.schulmanager` | The binding, structured like a bundle in openhab-addons                    |
| `examples/conf`                            | Things, items, rules, Main UI widgets and page (texts in German)           |
| `tools/standalone-build`                   | Build without Maven against API stubs (for quick local builds)             |
| `.github/workflows/build.yml`              | Maven build inside an openhab-addons checkout, releases on tags `v<version>`     |

## Building

The regular build runs on GitHub Actions: it copies the bundle into a checkout of [openhab-addons](https://github.com/openhab/openhab-addons) and builds it with Maven, including the null analysis, static code analysis and formatting checks of openHAB.

Locally the same works with:

```shell
git clone --depth 1 --branch 5.3.0 https://github.com/openhab/openhab-addons
cp -r bundles/org.openhab.binding.schulmanager openhab-addons/bundles/
# add <module>org.openhab.binding.schulmanager</module> to openhab-addons/bundles/pom.xml
cd openhab-addons && mvn spotless:apply install -pl :org.openhab.binding.schulmanager
```

Without Maven, `tools/standalone-build/build.sh` compiles the bundle with plain `javac` against API stubs (JDK 21; gson, slf4j-api and the Jetty 12.1 jars `jetty-client`, `jetty-http`, `jetty-io`, `jetty-util` from an openHAB installation in `tools/standalone-build/lib`).

## Privacy

The binding only reads data. It never confirms, answers or deletes anything in Schulmanager.
Credentials stay in your openHAB configuration; a remembered two-factor device is stored in the openHAB storage (`$OPENHAB_USERDATA/jsondb`).
Please remove personal data (names, IDs, letter texts) from logs before posting them in issues.

## License

[Eclipse Public License 2.0](LICENSE), like openHAB.
The login flow and the API calls are based on the Home Assistant integration [Schulmanager-homeassistant](https://github.com/MrIcemanLE/Schulmanager-homeassistant) by MrIcemanLE (MIT License), see [NOTICE](bundles/org.openhab.binding.schulmanager/NOTICE).
