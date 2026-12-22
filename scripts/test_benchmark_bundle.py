"""Regression tests for the benchmark bundle generator."""

import hashlib
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from xml.etree import ElementTree

import benchmark_bundle


class BenchmarkBundleTest(unittest.TestCase):
    @unittest.skipUnless(sys.version_info >= (3, 9), "requires usedforsecurity")
    def test_inventory_checksum_with_restricted_md5(self):
        md5 = hashlib.md5

        def restricted_md5(data, *, usedforsecurity=True):
            if usedforsecurity:
                raise ValueError("MD5 is disabled for security use")
            return md5(data, usedforsecurity=False)

        with tempfile.TemporaryDirectory() as tmp:
            with patch.object(hashlib, "md5", restricted_md5):
                benchmark_bundle.generate(tmp, 2)

            inventory = (Path(tmp) / "collection_benchmark.csv").read_bytes()
            label = ElementTree.parse(Path(tmp) / "collection_benchmark.xml")
            self.assertEqual(
                label.findtext(".//{*}md5_checksum"),
                md5(inventory, usedforsecurity=False).hexdigest(),
            )
