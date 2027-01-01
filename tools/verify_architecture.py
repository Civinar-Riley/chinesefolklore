"""Check that architectural resources reproduce from their maintained generators."""
import hashlib
import json
import tempfile
from pathlib import Path
import joinery
import parts
import temple


def verify():
    project=Path(__file__).resolve().parents[1]
    assets=project/'src/main/resources/assets/chinese_folklore'
    with tempfile.TemporaryDirectory(prefix='folklore-architecture-') as temp:
        root=Path(temp);generated=root/'assets'
        (generated/'models/block').mkdir(parents=True)
        (generated/'blockstates').mkdir()
        joinery.architectural_parts(generated)
        count=0
        for file in generated.rglob('*.json'):
            expected=json.loads(file.read_text(encoding='utf8'))
            actual=json.loads((assets/file.relative_to(generated)).read_text(encoding='utf8'))
            assert actual==expected,file.relative_to(generated)
            for element in actual.get('elements',[]):
                assert all(-16<=lo<hi<=32 for lo,hi in zip(element['from'],element['to'])),file
                for face in element['faces'].values():
                    assert all(0<=uv<=16 for uv in face.get('uv',[])),(file,face)
            for texture in actual.get('textures',{}).values():
                if texture.startswith('chinese_folklore:'):
                    assert (assets/'textures'/texture.split(':')[1]).with_suffix('.png').is_file(),texture
            count+=1
        java=root/'src/main/java/com/civinar/chinesefolklore';java.mkdir(parents=True)
        parts.generate_java(root)
        target='src/main/java/com/civinar/chinesefolklore/BuildingParts.java'
        assert (root/target).read_text(encoding='utf8')==(project/target).read_text(encoding='utf8')
        # Keep generated worldgen metadata in the temporary output as well.
        original=temple.D;temple.D=root/'data';temple.D.mkdir()
        import shutil
        shutil.copytree(original,temple.D,dirs_exist_ok=True)
        import mortuary
        original_mortuary=mortuary.D;mortuary.D=temple.D
        try:temple.temple()
        finally:temple.D=original;mortuary.D=original_mortuary
        target='structure/taoist_temple/courtyard.nbt'
        assert (root/'data'/target).read_bytes()==(original/target).read_bytes(),'temple template differs'
        result=dict(generated_json=count,java='identical',temple='identical',
                    temple_sha256=hashlib.sha256((original/target).read_bytes()).hexdigest())
        print(json.dumps(result,indent=2))
        return result


if __name__=='__main__':verify()
