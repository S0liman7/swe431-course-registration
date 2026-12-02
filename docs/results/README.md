# Results

This folder holds the generated evidence for the submission. Build it with one command from the project folder:

```bash
powershell -ExecutionPolicy Bypass -File tools\build-report.ps1
```

The script runs `mvn clean verify`, copies the results here, applies the colorful theme to the coverage report and writes `report-data.js` for the dashboard. Add `-SkipBuild` to reuse the last build.

| File | What it is |
|---|---|
| `index.html` | **Dashboard**: open it in a browser. Test counts per member, coverage rings, coverage by class, the control-flow graph and the assignment checklist |
| `report-data.js` | Data for the dashboard (generated, do not edit) |
| `coverage/` | JaCoCo coverage report, a copy of `target/site/jacoco/` (open `coverage/index.html`) |
| `surefire-reports/` | JUnit results as `.txt` and `.xml`, a copy of `target/surefire-reports/` |
| `coverage.png` | Screenshot of the JaCoCo summary page |
| `dashboard.png` | Screenshot of the dashboard |
| `junit-run.png` | Screenshot of the console showing `Tests run: 77, Failures: 0, Errors: 0` (take this one yourself) |

Without the script, run `mvn clean verify` and copy the two folders by hand. The dashboard needs `report-data.js`, which only the script creates.
