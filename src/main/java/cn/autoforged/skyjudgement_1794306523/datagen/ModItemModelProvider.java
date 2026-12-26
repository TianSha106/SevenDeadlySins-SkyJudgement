package cn.autoforged.skyjudgement_1794306523.datagen;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, SkyJudgementMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        // 需求 2：镰刀保留放大的持握/展示模型；暴怒断剑改回和普通剑一致的默认模型大小。
        enlargedSickleItem(ModItems.ARROGANT_SICKLE);
        handheldItem(ModItems.FURY_BROKEN_SWORD);
        enlargedSpearItem(ModItems.LAZYNESS_SPEAR);
        bowItem(ModItems.LUST_BOWL);
        generatedItem(ModItems.LIMIT_BREAK_TRIGGER);
        generatedItem(ModItems.LIMIT_BREAK_PREAL);
    }

    /**
     * 普通平面物品模型（破限器 / 破限宝珠）。
     */
    private void generatedItem(RegistryObject<Item> item) {
        withExistingParent(item.getId().getPath(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "item/generated"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + item.getId().getPath()));
    }

    /**
     * 色欲之弓：普通弓模型 + pulling/pull 谓词切换三张拉弓贴图。
     */
    private void bowItem(RegistryObject<Item> item) {
        String path = item.getId().getPath();
        ResourceLocation generated = ResourceLocation.fromNamespaceAndPath("minecraft", "item/generated");
        ItemModelBuilder base = withExistingParent(path, generated)
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + path));
        applyBowTransforms(base);
        // 拉弓模型也直接补上同样的 display 变换，避免 datagen 依赖同批次生成的自定义父模型。
        ItemModelBuilder pulling0 = withExistingParent(path + "_pulling_0", generated)
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + path + "_pulling_0"));
        applyBowTransforms(pulling0);
        ItemModelBuilder pulling1 = withExistingParent(path + "_pulling_1", generated)
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + path + "_pulling_1"));
        applyBowTransforms(pulling1);
        ItemModelBuilder pulling2 = withExistingParent(path + "_pulling_2", generated)
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + path + "_pulling_2"));
        applyBowTransforms(pulling2);
        ResourceLocation pulling = ResourceLocation.fromNamespaceAndPath("minecraft", "pulling");
        ResourceLocation pull = ResourceLocation.fromNamespaceAndPath("minecraft", "pull");
        base.override().predicate(pulling, 1.0F).model(pulling0).end()
                .override().predicate(pulling, 1.0F).predicate(pull, 0.65F).model(pulling1).end()
                .override().predicate(pulling, 1.0F).predicate(pull, 0.9F).model(pulling2).end();
    }

    /**
     * 与先例 vanilla 弓一致：补上第三人称 / 第一人称的显示变换，
     * 否则史诗战斗用物品渲染器持握时会以默认平面物品姿态出现。
     */
    private void applyBowTransforms(ItemModelBuilder model) {
        model.transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                    .rotation(-80.0F, 260.0F, -40.0F).translation(-1.0F, -2.0F, 2.5F).scale(0.9F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                    .rotation(-80.0F, -280.0F, 40.0F).translation(-1.0F, -2.0F, 2.5F).scale(0.9F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                    .rotation(0.0F, -90.0F, 25.0F).translation(1.13F, 3.2F, 1.13F).scale(0.68F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                    .rotation(0.0F, 90.0F, -25.0F).translation(1.13F, 3.2F, 1.13F).scale(0.68F).end()
                .end();
    }

    private void handheldItem(RegistryObject<Item> item) {
        withExistingParent(item.getId().getPath(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "item/handheld"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + item.getId().getPath()));
    }

    /**
     * 懒惰之枪：持握/掉落/展示时放大到接近玩家身高，但 GUI 保持默认大小，
     * 让背包里正常显示 lazyness_spear.png 贴图。
     */
    private void enlargedSpearItem(RegistryObject<Item> item) {
        ItemModelBuilder model = withExistingParent(item.getId().getPath(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "item/handheld"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + item.getId().getPath()));
        model.transforms()
                .transform(ItemDisplayContext.GROUND)
                    .rotation(0.0F, 0.0F, 0.0F).translation(0.0F, 2.0F, 0.0F).scale(2.0F).end()
                .transform(ItemDisplayContext.FIXED)
                    .rotation(0.0F, 180.0F, 0.0F).scale(2.6F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                    .rotation(0.0F, -90.0F, 55.0F).translation(0.0F, 4.0F, 0.5F).scale(2.4F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                    .rotation(0.0F, 90.0F, -55.0F).translation(0.0F, 4.0F, 0.5F).scale(2.4F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                    .rotation(0.0F, -90.0F, 25.0F).translation(1.13F, 3.2F, 1.13F).scale(1.85F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                    .rotation(0.0F, 90.0F, -25.0F).translation(1.13F, 3.2F, 1.13F).scale(1.85F).end()
                .end();
    }

    private void enlargedSickleItem(RegistryObject<Item> item) {
        ItemModelBuilder model = withExistingParent(item.getId().getPath(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "item/handheld"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(
                        SkyJudgementMod.MOD_ID, "item/" + item.getId().getPath()));
        // 需求 1：镰刀在持握/展示/物品栏中的模型整体再放大一些。
        model.transforms()
                .transform(ItemDisplayContext.GUI).scale(1.15F).end()
                .transform(ItemDisplayContext.GROUND)
                    .rotation(0.0F, 0.0F, 0.0F).translation(0.0F, 2.0F, 0.0F).scale(1.35F).end()
                .transform(ItemDisplayContext.FIXED)
                    .rotation(0.0F, 180.0F, 0.0F).scale(2.6F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                    .rotation(0.0F, -90.0F, 55.0F).translation(0.0F, 4.0F, 0.5F).scale(2.4F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                    .rotation(0.0F, 90.0F, -55.0F).translation(0.0F, 4.0F, 0.5F).scale(2.4F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                    .rotation(0.0F, -90.0F, 25.0F).translation(1.13F, 3.2F, 1.13F).scale(1.85F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                    .rotation(0.0F, 90.0F, -25.0F).translation(1.13F, 3.2F, 1.13F).scale(1.85F).end()
                .end();
    }
}
