import subprocess,sys,re
cp=sys.argv[1]
def jp(c,pat=None):
    r=subprocess.run(['javap','-cp',cp,c],capture_output=True,text=True)
    for l in (r.stdout or r.stderr).split('\n'):
        if pat is None or re.search(pat,l): print(l)
jp('net.minecraft.client.KeyMapping')
jp('com.mojang.blaze3d.platform.InputConstants','getKey|KEY_ESCAPE|KEY_E\\b')
jp('net.minecraft.client.input.KeyEvent')
jp('net.minecraft.client.Options','keyMappings|save|setKey|keyInventory')
jp('net.minecraft.client.gui.components.AbstractButton')
jp('net.minecraft.client.gui.components.Button')
