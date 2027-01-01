# Copyright (C) 2026 The AviumUI Project
# SPDX-License-Identifier: Apache-2.0
#
# Include this makefile in product configuration (e.g., vendor/avium/config/packages.mk):
#   $(call inherit-product-if-exists, packages/modules/LosHalShim/loshalshim.mk)

PRODUCT_PACKAGES += \
    com.avium.loshalshim \
    LosHalShimSettings \
    framework_compatibility_matrix.loshalshim.xml \
    org.lineageos.platform.xml

PRODUCT_APEX_SYSTEM_SERVER_JARS += \
    com.avium.loshalshim:service-avium-loshalshim
