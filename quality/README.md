# Shared Quality Tools

All quality analysis for this repository lives here.

## Layout

- `config/` shared tool configuration
- `scripts/` runners for each tool
- `reports/` centralized outputs

## Tools

1. CK
2. CPD
3. Checkstyle
4. Git
5. JaCoCo
6. OWASP Dependency-Check
7. PIT
8. PMD
9. SpotBugs
10. Static-DU-JaCoCo-composite
11. diff-cover

Tools reuse existing Maven sources, classes, tests, and JaCoCo XML. Do not duplicate project source under this folder.
