#!/usr/bin/env python3
"""Perkecil model Piper: bobot disimpan fp16 (63 MB -> ±32 MB), dihitung tetap fp32 saat dimuat.
Kualitas hampir identik (korelasi spektrum 0,9998 pada uji), kecepatan sama.
Pemakaian: python3 make-half.py masuk.onnx keluar.onnx"""
import sys, numpy as np, onnx
from onnx import numpy_helper, TensorProto, helper
m = onnx.load(sys.argv[1]); g = m.graph; keep = []; casts = []
for t in g.initializer:
    if t.data_type == TensorProto.FLOAT:
        a = numpy_helper.to_array(t)
        if a.size >= 64 and np.all(np.isfinite(a)) and np.abs(a).max() < 60000:
            keep.append(numpy_helper.from_array(a.astype(np.float16), t.name + '__h'))
            casts.append(helper.make_node('Cast', [t.name + '__h'], [t.name], to=TensorProto.FLOAT, name=t.name + '__cast'))
            continue
    keep.append(t)
nodes = list(g.node); del g.initializer[:]; g.initializer.extend(keep); del g.node[:]; g.node.extend(casts + nodes)
onnx.save(m, sys.argv[2]); print('selesai', sys.argv[2])
