"""Regenerate coffin models in isolation, preserving byte-identical unrelated resources."""
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import casket_art, craft, king, mortuary


def generate():
    target = mortuary.A
    with TemporaryDirectory(prefix='coffin-lids-') as directory:
        staged = Path(directory)
        for module in (mortuary, casket_art, craft, king):
            module.A = staged
        mortuary.models()
        king.chained()
        changed = []
        for source in sorted(staged.rglob('*.json')):
            destination = target / source.relative_to(staged)
            if destination.exists() and json.loads(destination.read_text(encoding='utf8')) == json.loads(source.read_text(encoding='utf8')):
                continue
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(source.read_bytes())
            changed.append(destination.relative_to(target).as_posix())
        print('Updated', len(changed), 'coffin resources:')
        print('\n'.join(changed))


if __name__ == '__main__':
    generate()
