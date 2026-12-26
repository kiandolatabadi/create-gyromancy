"""Rebuilds everything that isn't code. Run: python3 tools/make_assets.py"""
import make_art, make_models, make_ponder, make_sounds, make_stuff, make_text, make_textures, make_wheels

for step in (make_textures, make_models, make_wheels, make_stuff, make_art, make_ponder, make_text, make_sounds):
    step.main()
