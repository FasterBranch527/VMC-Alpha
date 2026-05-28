# Credits

## Predecessor Projects

VMC Alpha is a fresh implementation of a Minecraft virtual-computer peripheral mod. Two predecessor projects informed the architecture and may be the upstream source of textures, models, or language strings incorporated in future releases:

### VirtualMC

- **Repository:** https://github.com/VirtualMC/VirtualMC (or equivalent upstream location)
- **License:** GPL-3.0-or-later (verify against the upstream repository before reuse)
- **Role:** Original implementation of the peripheral placement system, `LookAtVector` / `OwnerUUID` entity data model, and creative-tab layout that this mod's design is based on.

### new-vm-computers

- **Repository:** https://github.com/new-vm-computers/new-vm-computers (or equivalent upstream location)
- **License:** GPL-3.0-or-later (verify against the upstream repository before reuse)
- **Role:** Successor project whose peripheral entity patterns and item catalogue structure were also studied during the design of VMC Alpha.

---

## Current Asset Status

### Placeholder Textures

All texture files currently bundled under `src/main/resources/assets/vmcalpha/textures/item/` are **placeholder 16×16 PNG stubs** created specifically for this release. They are original work and are **not** sourced from VirtualMC or new-vm-computers.

Once real textures are sourced from the predecessor projects (or created from scratch), each replaced file will be listed in the table below with its upstream origin and the applicable license.

### Items Requiring Attribution Once Real Textures Are Sourced

The following 25 item paths will need per-file attribution entries in this table when their placeholder textures are replaced with assets derived from a predecessor project:

| Item path | Texture file | Upstream origin | Upstream license |
|---|---|---|---|
| `flatscreen` | `assets/vmcalpha/textures/item/flatscreen.png` | _placeholder — original work_ | GPL-3.0-only |
| `crt_screen` | `assets/vmcalpha/textures/item/crt_screen.png` | _placeholder — original work_ | GPL-3.0-only |
| `walltv` | `assets/vmcalpha/textures/item/walltv.png` | _placeholder — original work_ | GPL-3.0-only |
| `keyboard` | `assets/vmcalpha/textures/item/keyboard.png` | _placeholder — original work_ | GPL-3.0-only |
| `mouse` | `assets/vmcalpha/textures/item/mouse.png` | _placeholder — original work_ | GPL-3.0-only |
| `mouse_pad` | `assets/vmcalpha/textures/item/mouse_pad.png` | _placeholder — original work_ | GPL-3.0-only |
| `pc_case` | `assets/vmcalpha/textures/item/pc_case.png` | _placeholder — original work_ | GPL-3.0-only |
| `pc_case_sidepanel` | `assets/vmcalpha/textures/item/pc_case_sidepanel.png` | _placeholder — original work_ | GPL-3.0-only |
| `motherboard` | `assets/vmcalpha/textures/item/motherboard.png` | _placeholder — original work_ | GPL-3.0-only |
| `motherboard64` | `assets/vmcalpha/textures/item/motherboard64.png` | _placeholder — original work_ | GPL-3.0-only |
| `ram_64m` | `assets/vmcalpha/textures/item/ram_64m.png` | _placeholder — original work_ | GPL-3.0-only |
| `ram_256m` | `assets/vmcalpha/textures/item/ram_256m.png` | _placeholder — original work_ | GPL-3.0-only |
| `ram_1g` | `assets/vmcalpha/textures/item/ram_1g.png` | _placeholder — original work_ | GPL-3.0-only |
| `ram_2g` | `assets/vmcalpha/textures/item/ram_2g.png` | _placeholder — original work_ | GPL-3.0-only |
| `ram_4g` | `assets/vmcalpha/textures/item/ram_4g.png` | _placeholder — original work_ | GPL-3.0-only |
| `cpu2` | `assets/vmcalpha/textures/item/cpu2.png` | _placeholder — original work_ | GPL-3.0-only |
| `cpu4` | `assets/vmcalpha/textures/item/cpu4.png` | _placeholder — original work_ | GPL-3.0-only |
| `cpu6` | `assets/vmcalpha/textures/item/cpu6.png` | _placeholder — original work_ | GPL-3.0-only |
| `gpu` | `assets/vmcalpha/textures/item/gpu.png` | _placeholder — original work_ | GPL-3.0-only |
| `harddrive` | `assets/vmcalpha/textures/item/harddrive.png` | _placeholder — original work_ | GPL-3.0-only |
| `pc_case_no_panel` | `assets/vmcalpha/textures/item/pc_case_no_panel.png` | _placeholder — original work_ | GPL-3.0-only |
| `pc_case_only_panel` | `assets/vmcalpha/textures/item/pc_case_only_panel.png` | _placeholder — original work_ | GPL-3.0-only |
| `pc_case_glass_panel` | `assets/vmcalpha/textures/item/pc_case_glass_panel.png` | _placeholder — original work_ | GPL-3.0-only |
| `tablet` | `assets/vmcalpha/textures/item/tablet.png` | _placeholder — original work_ | GPL-3.0-only |
| `package` | `assets/vmcalpha/textures/item/package.png` | _placeholder — original work_ | GPL-3.0-only |

---

## License of Current Assets

All assets currently bundled in this release (texture stubs, model JSONs, language strings) are **original work** created for VMC Alpha and are licensed under **GPL-3.0-only**, the same license as the mod's source code. See `LICENSE` at the project root for the full license text.

When assets from VirtualMC or new-vm-computers are incorporated in a future release, this file will be updated to reflect the per-file upstream origin and confirm GPL compatibility before inclusion.
