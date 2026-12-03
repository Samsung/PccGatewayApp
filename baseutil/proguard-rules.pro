# Consumer rules for the baseutil library.
#
# Logger resolves nothing by reflection and holds no manifest entry point, so it
# needs no keep rules of its own.  The consuming application keeps its own
# classes; see app/proguard-rules.pro.
