# Map sources and local setup

The original code expects 22 maps. This repository contains the maintainer's `island1.schem` and `plot1.schem`. The 20 third-party files below are excluded because permission to redistribute them has not been established.

## Mines A to R

Visit [pakalewffi](https://www.planetminecraft.com/member/pakalewffi/)'s project page for each mine. Follow the author's download instructions and terms. The expected filenames are `basic-mine-a-schematic.schem` through `basic-mine-r-schematic.schem`.

[A](https://www.planetminecraft.com/project/prison-mine---basicminea/) · [B](https://www.planetminecraft.com/project/prison-mine---basicmineb/) · [C](https://www.planetminecraft.com/project/prison-mine---basicminec/) · [D](https://www.planetminecraft.com/project/prison-mine---basicmined/) · [E](https://www.planetminecraft.com/project/prison-mine---basicminee/) · [F](https://www.planetminecraft.com/project/prison-mine---basicminef/) · [G](https://www.planetminecraft.com/project/prison-mine---basicmineg/) · [H](https://www.planetminecraft.com/project/prison-mine---basicmineh/) · [I](https://www.planetminecraft.com/project/prison-mine---basicminei/) · [J](https://www.planetminecraft.com/project/prison-mine---basicminej/) · [K](https://www.planetminecraft.com/project/prison-mine---basicminek/) · [L](https://www.planetminecraft.com/project/prison-mine-basicminel/) · [M](https://www.planetminecraft.com/project/prison-mine-basicminem/) · [N](https://www.planetminecraft.com/project/prison-mine-basicminen/) · [O](https://www.planetminecraft.com/project/prison-mine-basic-mine-o/) · [P](https://www.planetminecraft.com/project/prison-mine-basic-mine-p/) · [Q](https://www.planetminecraft.com/project/prison-mine-basic-mine-q/) · [R](https://www.planetminecraft.com/project/prison-mine-basic-mine-r/)

## Lobby and boss arena

| File expected by the game | Builder | Original project |
| --- | --- | --- |
| `LobbyCerto.schem` | [BAC BUILDS](https://www.planetminecraft.com/member/bac_builds/) | [Free Lobby / Spawn Medieval Theme](https://www.planetminecraft.com/project/free-lobby-spawn-medieval-theme/) |
| `Boss_area.schem` | [chumakmak](https://www.planetminecraft.com/member/chumakmak/) | [Void Runic Arena](https://www.planetminecraft.com/project/void-runic-arena/) |

## Local setup

1. Open the linked project pages, read the current terms and obtain the files from the builders where permitted. If a download is unavailable or a use is unclear, contact the builder. The retired `spawn1.schem` is unused and omitted.
2. For private development, place compatible files in `src/main/resources/data/prisonrankup/schematics/` with the exact names listed in the [manifest](../src/main/resources/data/prisonrankup/schematics/manifest.json).
3. Before building, run the following PowerShell check from the repository root. Each file must match the digest expected by the original game.

```powershell
$dir = 'src/main/resources/data/prisonrankup/schematics'
$maps = Get-Content -Raw (Join-Path $dir 'manifest.json') | ConvertFrom-Json
foreach ($map in $maps) {
    $path = Join-Path $dir $map.file
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        Write-Warning "Missing $($map.file)"
    } elseif ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -ne $map.sha256) {
        Write-Warning "Different file $($map.file)"
    }
}
```

The linked projects identify the original builds. Upstream downloads may differ from the selections, edits and marker signs used in Sky Prison. Renaming a file cannot resolve a checksum mismatch. If the exact revision is unavailable, the affected area cannot be loaded from this checkout. Do not bypass the integrity checks.

The original packaging script can include local files in both source archives and JARs. Keep these outputs private unless you have permission for the intended distribution. The repository licenses do not cover the excluded maps.
