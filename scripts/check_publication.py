# SPDX-License-Identifier: GPL-3.0-or-later
"""Check the local KMP publication before the release job receives any secrets."""

import json
import sys
from io import BytesIO
from pathlib import Path
from xml.etree import ElementTree
from zipfile import ZipFile

GROUP = "io.github.reverienook"
ARTIFACT = "revo-ui"
PLATFORMS = {"revo-ui-android": "aar", "revo-ui-desktop": "jar"}
REPOSITORY = Path(__file__).resolve().parents[1] / "revo-ui/build/verification-repo" / GROUP.replace(".", "/")


def check_pom(path, module, version):
    pom = ElementTree.parse(path).getroot()
    ns = {"": "http://maven.apache.org/POM/4.0.0"}
    for field, expected in (("groupId", GROUP), ("artifactId", module), ("version", version)):
        if pom.findtext(field, namespaces=ns) != expected:
            raise ValueError(f"{path.name} has an unexpected {field}")
    for field in (
        "name", "description", "url", "licenses/license/name", "licenses/license/url",
        "developers/developer/name", "scm/url", "scm/connection", "scm/developerConnection",
    ):
        if not (pom.findtext(field, namespaces=ns) or "").strip():
            raise ValueError(f"{path.name} is missing {field}")


def check_metadata(path, version):
    variants = json.loads(path.read_text())["variants"]
    links = [variant["available-at"] for variant in variants if "available-at" in variant]
    if {link["module"] for link in links} != set(PLATFORMS):
        raise ValueError("Root module must reference both Android and desktop publications")
    for link in links:
        if link["group"] != GROUP or link["version"] != version or not (path.parent / link["url"]).is_file():
            raise ValueError(f"Invalid Gradle metadata link to {link['module']}")


def check_publication(module, extension, version):
    directory = REPOSITORY / module / version
    stem = f"{module}-{version}"
    check_pom(directory / f"{stem}.pom", module, version)
    metadata = directory / f"{stem}.module"
    if module == ARTIFACT:
        check_metadata(metadata, version)
    with ZipFile(directory / f"{stem}-sources.jar") as sources:
        if not any(name.endswith("/revo/ui/RevoTheme.kt") for name in sources.namelist()):
            raise ValueError(f"Missing shared sources in {stem}")
    with ZipFile(directory / f"{stem}-javadoc.jar") as docs:
        if not docs.read("index.html").strip():
            raise ValueError(f"Missing Dokka index in {stem}")
    with ZipFile(directory / f"{stem}.{extension}") as binary:
        if extension == "aar":
            with ZipFile(BytesIO(binary.read("classes.jar"))) as classes:
                names = classes.namelist()
        else:
            names = binary.namelist()
        if module != ARTIFACT and "top/reverienook/revo/ui/RevoTheme.class" not in names:
            raise ValueError(f"Library classes missing from {stem}")
        if any("/showcase/" in name for name in names):
            raise ValueError(f"Showcase packaged in {stem}")
    print(f"Verified {GROUP}:{module}:{version}")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Usage: python3 scripts/check_publication.py VERSION")
    for module, extension in {ARTIFACT: "jar", **PLATFORMS}.items():
        check_publication(module, extension, sys.argv[1])
